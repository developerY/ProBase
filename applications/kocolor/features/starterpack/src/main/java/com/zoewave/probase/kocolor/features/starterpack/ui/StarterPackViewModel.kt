package com.zoewave.probase.kocolor.features.starterpack.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.kocolor.db.entity.InstalledPackEntity
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrand
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrandPreferences
import com.zoewave.probase.kocolor.features.starterpack.data.StarterPackRepository
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StarterPackUiState(
    val availablePacks: List<PackInfo> = emptyList(),
    val installedPacks: List<InstalledPackEntity> = emptyList(),
    val seedingState: SeedingState = SeedingState.Idle,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: String = "ALL",
    val selectedBrand: CatalogBrand = CatalogBrand.KOCOLOR,
    val filteredSearchIndex: Map<String, List<String>> = emptyMap(),
    val ownedProductIds: Set<String> = emptySet()
)

sealed class StarterPackEvent {
    data class OnIngestPack(val pack: PackInfo) : StarterPackEvent()
    data class OnWipePack(val packId: String) : StarterPackEvent()
    data object RefreshManifest : StarterPackEvent()
    data class SearchQueryChanged(val query: String) : StarterPackEvent()
    data class CategorySelected(val category: String) : StarterPackEvent()
    data class BrandSelected(val brand: CatalogBrand) : StarterPackEvent()
}

@OptIn(FlowPreview::class)
@HiltViewModel
class StarterPackViewModel @Inject constructor(
    private val repository: StarterPackRepository,
    private val syncRepository: PackSyncRepository,
    private val brandPreferences: CatalogBrandPreferences
) : ViewModel() {

    /** Convenience constructor preserving compatibility with existing unit tests. */
    constructor(
        repository: StarterPackRepository,
        syncRepository: PackSyncRepository
    ) : this(repository, syncRepository, CatalogBrandPreferences())

    private val _seedingState = MutableStateFlow<SeedingState>(SeedingState.Idle)
    private val _availablePacks = MutableStateFlow<List<PackInfo>>(emptyList())
    private val _isRefreshing = MutableStateFlow(false)
    private val _selectedCategory = MutableStateFlow("ALL")

    private val _searchQuery = MutableStateFlow("")
    private val _searchIndex = MutableStateFlow<Map<String, List<String>>>(emptyMap())

    val filteredSearchIndex: StateFlow<Map<String, List<String>>> = _searchQuery
        .debounce(300L)
        .distinctUntilChanged()
        .combine(_searchIndex) { query, index ->
            if (query.isBlank()) index
            else index.filter { (_, tokens) ->
                tokens.any { it.contains(query, ignoreCase = true) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val uiState: StateFlow<StarterPackUiState> = combine(
        _availablePacks,
        syncRepository.getInstalledPacks(),
        _seedingState,
        _isRefreshing,
        _searchQuery,
        _selectedCategory,
        brandPreferences.selectedBrand,
        filteredSearchIndex,
        syncRepository.ownedProductIds
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        StarterPackUiState(
            availablePacks = args[0] as List<PackInfo>,
            installedPacks = args[1] as List<InstalledPackEntity>,
            seedingState = args[2] as SeedingState,
            isRefreshing = args[3] as Boolean,
            searchQuery = args[4] as String,
            selectedCategory = args[5] as String,
            selectedBrand = args[6] as CatalogBrand,
            filteredSearchIndex = args[7] as Map<String, List<String>>,
            ownedProductIds = args[8] as Set<String>
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StarterPackUiState())

    init {
        refreshManifest()
        fetchSearchIndex()
    }

    private fun fetchSearchIndex() {
        viewModelScope.launch {
            try {
                _searchIndex.value = repository.getSearchIndex()
            } catch (e: Exception) {
                Log.e("StarterPackVM", "Failed to fetch search index", e)
            }
        }
    }

    fun onEvent(event: StarterPackEvent) {
        when (event) {
            is StarterPackEvent.OnIngestPack -> ingestPack(event.pack)
            is StarterPackEvent.OnWipePack -> wipePack(event.packId)
            StarterPackEvent.RefreshManifest -> refreshManifest()
            is StarterPackEvent.SearchQueryChanged -> _searchQuery.value = event.query
            is StarterPackEvent.CategorySelected -> _selectedCategory.value = event.category
            is StarterPackEvent.BrandSelected -> {
                brandPreferences.selectBrand(event.brand)
                _selectedCategory.value = "ALL"
            }
        }
    }

    private fun refreshManifest() {
        viewModelScope.launch {
            _isRefreshing.value = true
            syncRepository.fetchManifest()
                .onSuccess { packs ->
                    _availablePacks.value = packs
                    // Automatically select Zoe Nude if offline and only Zoe Nude packs are available
                    val hasKoColor = packs.any { CatalogBrand.KOCOLOR.matchesPack(it) }
                    val hasZoeNude = packs.any { CatalogBrand.ZOE_NUDE.matchesPack(it) }
                    if (!hasKoColor && hasZoeNude) {
                        brandPreferences.selectBrand(CatalogBrand.ZOE_NUDE)
                    }
                    val heroUrls = packs.mapNotNull { it.heroImageUrl }.filter { it.isNotBlank() }
                    repository.prefetchUrls(heroUrls)
                }
                .onFailure { error ->
                    Log.e("StarterPackVM", "Failed to fetch manifest", error)
                }
            _isRefreshing.value = false
        }
    }

    private fun ingestPack(pack: PackInfo) {
        viewModelScope.launch {
            Log.d("StarterPackVM", "ingestPack: Starting ingestion for ${pack.id}")
            _seedingState.value = SeedingState.Loading

            syncRepository.ingestPack(pack)
                .onSuccess {
                    _seedingState.value = SeedingState.Success
                }
                .onFailure { error ->
                    val errorMessage = error.localizedMessage ?: "Ingestion Failed"
                    Log.e("StarterPackVM", "ingestPack: ERROR: $errorMessage")
                    _seedingState.value = SeedingState.Error(errorMessage)
                }
        }
    }

    private fun wipePack(packId: String) {
        viewModelScope.launch {
            _seedingState.value = SeedingState.Loading
            syncRepository.wipePack(packId)
                .onSuccess {
                    _seedingState.value = SeedingState.Success
                }
                .onFailure {
                    _seedingState.value = SeedingState.Error("Failed to wipe pack.")
                }
        }
    }
}
