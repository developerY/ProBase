package com.zoewave.probase.zoebrew.features.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.LocationFormatFilter
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LocationsUiState(
    val searchQuery: String = "",
    val selectedFilter: LocationFormatFilter = LocationFormatFilter.ALL_FORMATS,
    val isMapView: Boolean = false,
    val selectedLocationId: String = "loc_marina_dt",
    val selectedServiceMode: ServiceMode = ServiceMode.DRIVE_THROUGH,
    val activeTableToken: String? = null,
    val filteredLocations: List<ZoeBrewLocation> = emptyList(),
    val cafeFulfillmentPickerLocation: ZoeBrewLocation? = null,
    val tableTokenError: String? = null
)

@HiltViewModel
class LocationsViewModel @Inject constructor(
    private val catalogSyncRepository: ZoeBrewCatalogSyncRepository,
    private val preferencesRepository: ZoeBrewPreferencesRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(LocationFormatFilter.ALL_FORMATS)
    private val mapViewFlow = MutableStateFlow(false)
    private val cafeDialogLocationFlow = MutableStateFlow<ZoeBrewLocation?>(null)
    private val tableTokenErrorFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            catalogSyncRepository.ensureSeeded()
        }
    }

    val uiState: StateFlow<LocationsUiState> = combine(
        catalogSyncRepository.locationsFlow,
        preferencesRepository.selectedLocationIdFlow,
        preferencesRepository.selectedServiceModeFlow,
        preferencesRepository.activeTableTokenFlow,
        combine(
            searchQueryFlow,
            filterFlow,
            mapViewFlow,
            cafeDialogLocationFlow,
            tableTokenErrorFlow
        ) { query, filter, isMap, cafeLoc, err ->
            FilterUiSnapshot(query, filter, isMap, cafeLoc, err)
        }
    ) { locations, selectedId, selectedMode, tableToken, snap ->
        val filtered = locations.filter { loc ->
            val matchesFilter = snap.filter.matches(loc.supportedServiceModes)
            val q = snap.query.trim()
            val matchesQuery = q.isEmpty() ||
                loc.displayName.contains(q, ignoreCase = true) ||
                loc.addressLine.contains(q, ignoreCase = true) ||
                "San Francisco 94123 94111 94102".contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }

        LocationsUiState(
            searchQuery = snap.query,
            selectedFilter = snap.filter,
            isMapView = snap.isMap,
            selectedLocationId = selectedId,
            selectedServiceMode = selectedMode,
            activeTableToken = tableToken,
            filteredLocations = filtered,
            cafeFulfillmentPickerLocation = snap.cafeLoc,
            tableTokenError = snap.tableError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocationsUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
    }

    fun onFormatFilterSelected(filter: LocationFormatFilter) {
        filterFlow.value = filter
    }

    fun toggleMapView() {
        mapViewFlow.value = !mapViewFlow.value
    }

    fun onSelectLocationClicked(
        location: ZoeBrewLocation,
        onComplete: () -> Unit
    ) {
        if (location.supportedServiceModes.size > 1) {
            tableTokenErrorFlow.value = null
            cafeDialogLocationFlow.value = location
        } else {
            viewModelScope.launch {
                preferencesRepository.selectLocationAndMode(
                    locationId = location.locationId,
                    serviceMode = location.primaryFormat
                )
                onComplete()
            }
        }
    }

    fun dismissCafePicker() {
        cafeDialogLocationFlow.value = null
        tableTokenErrorFlow.value = null
    }

    fun confirmCafeMode(
        location: ZoeBrewLocation,
        mode: ServiceMode,
        scannedOrSelectedTableToken: String?,
        onComplete: () -> Unit
    ) {
        if (mode == ServiceMode.CAFE_TABLE_DELIVERY) {
            val token = scannedOrSelectedTableToken?.trim().orEmpty()
            if (token !in location.validTableTokens) {
                tableTokenErrorFlow.value =
                    "Valid café table QR token required (e.g. ${location.validTableTokens.firstOrNull() ?: "ZB-TABLE-04"})."
                return
            }
        }
        viewModelScope.launch {
            preferencesRepository.selectLocationAndMode(
                locationId = location.locationId,
                serviceMode = mode,
                tableToken = if (mode == ServiceMode.CAFE_TABLE_DELIVERY) scannedOrSelectedTableToken else null
            )
            cafeDialogLocationFlow.value = null
            tableTokenErrorFlow.value = null
            onComplete()
        }
    }

    private data class FilterUiSnapshot(
        val query: String,
        val filter: LocationFormatFilter,
        val isMap: Boolean,
        val cafeLoc: ZoeBrewLocation?,
        val tableError: String?
    )
}
