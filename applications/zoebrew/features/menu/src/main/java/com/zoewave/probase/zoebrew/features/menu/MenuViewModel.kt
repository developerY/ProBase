package com.zoewave.probase.zoebrew.features.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*

data class MenuUiState(
    val categories: List<MenuCategoryId> = emptyList(),
    val products: List<Product> = emptyList(),
    val searchQuery: String = "",
    val activeDietaryFilters: Set<DietaryLabel> = emptySet(),
    val stationInterruptionNotice: String? = null
)

@HiltViewModel
class MenuViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilters = MutableStateFlow<Set<DietaryLabel>>(emptySet())

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun toggleDietaryFilter(label: DietaryLabel) {
        val current = _activeFilters.value.toMutableSet()
        if (current.contains(label)) current.remove(label) else current.add(label)
        _activeFilters.value = current
    }

    val uiState = combine(
        catalog.productsFlow,
        ordering.selectedLocationFlow,
        _searchQuery,
        _activeFilters
    ) { products, location, query, filters ->
        val filtered = products.filter { prod ->
            val matchesLocation = location == null || location.supportsEquipment(prod.requiredEquipment)
            val matchesQuery = query.isBlank() || prod.name.contains(query, ignoreCase = true) || prod.shortDescription.contains(query, ignoreCase = true)
            val matchesFilters = filters.isEmpty() || filters.all { it in prod.baseDietaryLabels }
            matchesLocation && matchesQuery && matchesFilters
        }
        val activeCategories = filtered.map { it.categoryId }.distinct().sortedBy { it.sortOrder }
        MenuUiState(
            categories = activeCategories,
            products = filtered,
            searchQuery = query,
            activeDietaryFilters = filters,
            stationInterruptionNotice = location?.stationInterruptionNotice
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, MenuUiState())
}
