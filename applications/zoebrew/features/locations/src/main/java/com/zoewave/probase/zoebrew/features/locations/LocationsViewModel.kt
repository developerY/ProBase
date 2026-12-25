package com.zoewave.probase.zoebrew.features.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation

data class LocationsUiState(
    val locations: List<ZoeBrewLocation> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val selectedLocationId: String? = null,
    val selectedServiceMode: ServiceMode? = null,
    /** Set once a new choice is stored, so the screen can close without cancelling the save. */
    val savedLocationName: String? = null,
    val canScanTableCode: Boolean = true
)

sealed interface LocationsEvent {
    data class SearchChanged(val query: String) : LocationsEvent
    data class Select(val location: ZoeBrewLocation, val mode: ServiceMode) : LocationsEvent
    data object SelectionHandled : LocationsEvent
}

@HiltViewModel
class LocationsViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val savedLocationName = MutableStateFlow<String?>(null)

    private fun updateSearchQuery(query: String) { searchQuery.value = query }

    private fun selectLocation(location: ZoeBrewLocation, mode: ServiceMode) {
        viewModelScope.launch {
            ordering.selectLocationAndMode(location, mode)
            savedLocationName.value = location.displayName
        }
    }

    val uiState = combine(
        catalog.locationsFlow,
        ordering.selectedLocationFlow,
        prefs.selectedServiceModeFlow,
        searchQuery
    ) { locations, selected, mode, rawQuery ->
        val query = rawQuery.trim()
        LocationsUiState(
            locations = locations.filter {
                it.displayName.contains(query, true) ||
                    it.addressLine.contains(query, true) ||
                    it.city.contains(query, true) ||
                    it.postalCode.contains(query, true)
            },
            searchQuery = rawQuery,
            isLoading = locations.isEmpty(),
            selectedLocationId = selected?.locationId,
            selectedServiceMode = selected?.let { if (mode in it.supportedServiceModes) mode else it.primaryFormat }
        )
    }.combine(savedLocationName) { state, savedName ->
        state.copy(savedLocationName = savedName)
    }.stateIn(viewModelScope, SharingStarted.Lazily, LocationsUiState())

    fun onEvent(event: LocationsEvent) {
        when (event) {
            is LocationsEvent.SearchChanged -> updateSearchQuery(event.query)
            is LocationsEvent.Select -> selectLocation(event.location, event.mode)
            LocationsEvent.SelectionHandled -> savedLocationName.value = null
        }
    }
}
