package com.zoewave.probase.ashbike.wear.features.rides

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.wear.data.sync.PendingRideSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RidesViewModel @Inject constructor(
    private val repo: BikeRideRepo,
    private val pendingRideSync: PendingRideSync,
    settings: AppSettingsRepository
) : ViewModel() {

    // The single source of truth for the UI
    val uiState: StateFlow<RidesUiState> = repo.getAllRides()
        .map { rides ->
            if (rides.isEmpty()) {
                RidesUiState.Success(emptyList()) as RidesUiState // Or create an Empty state
            } else {
                RidesUiState.Success(rides) as RidesUiState
            }
        }
        .catch { emit(RidesUiState.Error(it.message ?: "Unknown error occurred")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RidesUiState.Loading
        )

    // The ONLY public function exposed to the UI
    fun onEvent(event: RidesEvent) {
        when (event) {
            is RidesEvent.OnDeleteClick -> deleteRide(event.rideId)
            is RidesEvent.OnForceSyncClick -> syncRide(event.ride)
            is RidesEvent.OnRideClick -> {
                // Usually handled by Compose Navigation at the screen level,
                // but you can fire analytics or side-effects here if needed.
            }
        }
    }

    // --- Private Business Logic ---

    private fun deleteRide(rideId: String) {
        viewModelScope.launch {
            // Uses your exact delete method
            repo.deleteById(rideId)
        }
    }

    private fun syncRide(ride: BikeRide) {
        viewModelScope.launch {
            pendingRideSync.resend(ride.rideId)
        }
    }

    val units: StateFlow<UnitSystem> = settings.unitsFlow
        .map(UnitSystem::fromSetting)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UnitSystem.METRIC)

    /** Totals only, and live: the sync chip updates when the phone confirms the ride. */
    fun getRideFlow(rideId: String): Flow<BikeRide?> = repo.getRideFlow(rideId)

    /** The GPS points of a ride in order. A finished ride never changes, so this loads once. */
    fun getRoute(rideId: String): Flow<RouteUiState> = flow {
        val ride = repo.getRideById(rideId)
        emit(
            if (ride == null) RouteUiState.NotFound
            else RouteUiState.Loaded(ride.locations.sortedBy { it.timestamp })
        )
    }
}

sealed interface RouteUiState {
    data object Loading : RouteUiState
    data object NotFound : RouteUiState
    data class Loaded(val points: List<LocationPoint>) : RouteUiState
}
