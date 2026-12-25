package com.zoewave.probase.zoebrew.features.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LocationsUiState(
    val locations: List<ZoeBrewLocation> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val selectedLocationId: String? = null,
    val selectedServiceMode: com.zoewave.probase.zoebrew.model.ServiceMode = com.zoewave.probase.zoebrew.model.ServiceMode.WALK_UP_KIOSK
)

@HiltViewModel
class LocationsViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    fun updateSearchQuery(q: String) { _searchQuery.value = q }

    fun selectLocation(location: ZoeBrewLocation, mode: com.zoewave.probase.zoebrew.model.ServiceMode) {
        viewModelScope.launch {
            ordering.selectLocationAndMode(location, mode)
        }
    }

    val uiState = combine(
        catalog.locationsFlow,
        _searchQuery
    ) { locs, query ->
        val filtered = locs.filter {
            query.isBlank() || 
            it.displayName.contains(query, true) ||
            it.addressLine.contains(query, true) ||
            it.city.contains(query, true) ||
            it.postalCode.contains(query, true)
        }
        LocationsUiState(
            locations = filtered,
            searchQuery = query,
            isLoading = locs.isEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, LocationsUiState())
}
