package com.zoewave.probase.seacatz.mobile.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seacatz.brain.SeaCatzBrain
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.BrainReport
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.repository.LocationRepository
import com.seacatz.core.domain.repository.OceanRepository
import com.seacatz.core.domain.repository.PreferencesRepository
import com.seacatz.core.domain.repository.SafetyRepository
import com.seacatz.core.domain.repository.ScreenLoadState
import com.seacatz.core.domain.repository.ThemeMode
import com.seacatz.core.domain.repository.TripPlan
import com.seacatz.core.domain.repository.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SeaCatzUiState(
    val loadState: ScreenLoadState = ScreenLoadState.LOADING,
    val preferences: UserPreferences = UserPreferences(),
    val locations: List<CoastalLocation> = emptyList(),
    val activeLocation: CoastalLocation? = null,
    val mapInspectedLocation: CoastalLocation? = null,
    val snapshot: OceanSnapshot? = null,
    val brainReport: BrainReport? = null,
    val checklist: Map<String, Boolean> = emptyMap(),
    val activeTripPlan: TripPlan? = null,
    val isRefreshing: Boolean = false,
    val statusBannerMessage: String? = null,
    val nowEpochMs: Long = System.currentTimeMillis(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SeaCatzViewModel @Inject constructor(
    private val oceanRepository: OceanRepository,
    private val locationRepository: LocationRepository,
    private val safetyRepository: SafetyRepository,
    private val preferencesRepository: PreferencesRepository,
    private val brain: SeaCatzBrain,
) : ViewModel() {

    private val isRefreshingFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val mapInspectedIdFlow = MutableStateFlow<String?>(null)

    private val preferencesFlow = preferencesRepository.observePreferences()
    private val locationsFlow = locationRepository.observeLocations()

    private val activeSnapshotFlow = preferencesFlow.flatMapLatest { prefs ->
        oceanRepository.observeSnapshot(prefs.selectedLocationId)
    }

    private val checklistFlow = preferencesFlow.flatMapLatest { prefs ->
        safetyRepository.observeChecklist(prefs.selectedActivity)
    }

    private val tripPlanFlow = safetyRepository.observeActiveTripPlan()

    val uiState: StateFlow<SeaCatzUiState> = combine(
        combine(preferencesFlow, locationsFlow, activeSnapshotFlow) { prefs, locs, snap ->
            Triple(prefs, locs, snap)
        },
        combine(checklistFlow, tripPlanFlow, isRefreshingFlow, statusMessageFlow, mapInspectedIdFlow) { check, trip, refreshing, msg, mapId ->
            AuxState(check, trip, refreshing, msg, mapId)
        },
    ) { (prefs, locations, snapshot), aux ->
        val now = System.currentTimeMillis()
        val activeLoc = locations.firstOrNull { it.id == prefs.selectedLocationId }
            ?: snapshot?.location
            ?: locations.firstOrNull()

        val inspectedLoc = aux.mapInspectedId?.let { id -> locations.firstOrNull { it.id == id } }
            ?: activeLoc

        val syncedSnapshot = if (snapshot != null && activeLoc != null && snapshot.location.id == activeLoc.id) {
            snapshot.copy(location = activeLoc)
        } else {
            snapshot
        }

        val brainReport = syncedSnapshot?.let { snap ->
            brain.analyze(
                snapshot = snap,
                activity = prefs.selectedActivity,
                horizon = prefs.forecastHorizon,
                nowEpochMs = now,
                unitSystem = prefs.unitSystem,
            )
        }

        val loadState = when {
            activeLoc == null && locations.isEmpty() -> ScreenLoadState.LOADING
            activeLoc == null -> ScreenLoadState.NO_LOCATION
            syncedSnapshot == null -> ScreenLoadState.LOADING
            syncedSnapshot.isCachedOffline -> ScreenLoadState.OFFLINE
            syncedSnapshot.isPartial -> ScreenLoadState.PARTIAL
            else -> ScreenLoadState.CONTENT
        }

        SeaCatzUiState(
            loadState = loadState,
            preferences = prefs,
            locations = locations,
            activeLocation = activeLoc,
            mapInspectedLocation = inspectedLoc,
            snapshot = syncedSnapshot,
            brainReport = brainReport,
            checklist = aux.checklist,
            activeTripPlan = aux.tripPlan,
            isRefreshing = aux.isRefreshing,
            statusBannerMessage = aux.statusMessage,
            nowEpochMs = now,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SeaCatzUiState(),
    )

    fun selectActivity(activity: ActivityType) {
        viewModelScope.launch {
            preferencesRepository.updateSelectedActivity(activity)
        }
    }

    fun selectHorizon(horizon: ForecastHorizon) {
        viewModelScope.launch {
            preferencesRepository.updateForecastHorizon(horizon)
        }
    }

    fun selectLocation(locationId: String) {
        viewModelScope.launch {
            preferencesRepository.updateSelectedLocation(locationId)
            mapInspectedIdFlow.value = locationId
        }
    }

    fun inspectMapSpot(locationId: String) {
        mapInspectedIdFlow.value = locationId
    }

    fun toggleFavoriteActiveLocation() {
        val locId = uiState.value.activeLocation?.id ?: return
        viewModelScope.launch {
            locationRepository.toggleFavorite(locId)
        }
    }

    fun toggleFavorite(locationId: String) {
        viewModelScope.launch {
            locationRepository.toggleFavorite(locationId)
        }
    }

    fun refreshActiveLocation() {
        val loc = uiState.value.activeLocation ?: return
        if (isRefreshingFlow.value) return
        viewModelScope.launch {
            isRefreshingFlow.value = true
            statusMessageFlow.value = null
            val result = oceanRepository.refreshSnapshot(loc)
            result.fold(
                onSuccess = {
                    statusMessageFlow.value = "Updated from Open-Meteo Marine & Forecast."
                },
                onFailure = {
                    statusMessageFlow.value = "Offline or provider unreachable — showing cached readings."
                },
            )
            isRefreshingFlow.value = false
        }
    }

    fun dismissStatusBanner() {
        statusMessageFlow.value = null
    }

    fun saveUserPin(
        name: String,
        region: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        notes: String = "",
    ) {
        viewModelScope.launch {
            val pin = locationRepository.saveUserPin(
                name = name,
                region = region,
                latitude = latitude,
                longitude = longitude,
                timezoneId = timezoneId,
                notes = notes,
            )
            mapInspectedIdFlow.value = pin.id
            preferencesRepository.updateSelectedLocation(pin.id)
            statusMessageFlow.value = "Saved unverified user pin '${pin.name}'."
        }
    }

    fun deleteUserPin(locationId: String) {
        viewModelScope.launch {
            locationRepository.deleteUserPin(locationId)
            if (uiState.value.activeLocation?.id == locationId) {
                preferencesRepository.updateSelectedLocation("los-lances-norte")
            }
        }
    }

    fun toggleChecklistItem(itemLabel: String, checked: Boolean) {
        val activity = uiState.value.preferences.selectedActivity
        viewModelScope.launch {
            safetyRepository.toggleChecklistItem(activity, itemLabel, checked)
        }
    }

    fun saveTripPlan(plannedReturnTime: String, buddyNote: String) {
        val loc = uiState.value.activeLocation ?: return
        val activity = uiState.value.preferences.selectedActivity
        viewModelScope.launch {
            safetyRepository.saveTripPlan(
                TripPlan(
                    id = UUID.randomUUID().toString().take(8),
                    locationId = loc.id,
                    locationName = loc.name,
                    activity = activity,
                    plannedReturnTimeLabel = plannedReturnTime.trim().ifBlank { "18:30 local" },
                    buddyContactNote = buddyNote.trim().ifBlank { "Check in by message upon landing" },
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            statusMessageFlow.value = "Local check-in reminder saved (no background tracking)."
        }
    }

    fun clearTripPlan() {
        viewModelScope.launch {
            safetyRepository.clearTripPlan()
            statusMessageFlow.value = "Trip check-in reminder cleared."
        }
    }

    fun updateUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch {
            preferencesRepository.updateUnitSystem(unitSystem)
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.updateThemeMode(themeMode)
        }
    }

    fun completeOnboarding(locationId: String, activity: ActivityType, unitSystem: UnitSystem) {
        viewModelScope.launch {
            preferencesRepository.updateSelectedLocation(locationId)
            preferencesRepository.updateSelectedActivity(activity)
            preferencesRepository.updateUnitSystem(unitSystem)
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            oceanRepository.clearCache()
            statusMessageFlow.value = "Offline snapshot cache cleared."
        }
    }

    private data class AuxState(
        val checklist: Map<String, Boolean>,
        val tripPlan: TripPlan?,
        val isRefreshing: Boolean,
        val statusMessage: String?,
        val mapInspectedId: String?,
    )
}
