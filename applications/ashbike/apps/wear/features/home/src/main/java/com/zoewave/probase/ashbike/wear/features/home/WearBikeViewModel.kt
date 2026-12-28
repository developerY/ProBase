package com.zoewave.probase.ashbike.wear.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.ashbike.model.bike.BikeRideInfo
import com.zoewave.ashbike.model.bike.RideState
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.features.main.service.BikeForegroundService
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WearBikeViewModel @Inject constructor(
    private val serviceManager: BikeServiceManager,
    settings: AppSettingsRepository
) : ViewModel() {

    val uiState: StateFlow<WearBikeUiState> =
        combine(serviceManager.rideInfo, settings.unitsFlow) { ride, units ->
            WearBikeUiState(
                speedKmh = ride.currentSpeed.toFloat(),
                distanceMeters = ride.currentTripDistance * 1000f, // The service reports kilometres
                duration = ride.rideDuration,
                heartRate = ride.heartbeat ?: 0,
                calories = ride.caloriesBurned,
                status = ride.status(),
                units = UnitSystem.fromSetting(units)
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WearBikeUiState()
        )

    /** The large centre target: starts a ride, then pauses and resumes it. */
    fun onPrimaryAction(status: RideStatus) = serviceManager.sendCommand(
        when (status) {
            RideStatus.Idle -> BikeForegroundService.ACTION_START_RIDE
            RideStatus.AcquiringGps, RideStatus.Riding -> BikeForegroundService.ACTION_PAUSE_RIDE
            RideStatus.Paused -> BikeForegroundService.ACTION_RESUME_RIDE
        }
    )

    fun onStop() = serviceManager.sendCommand(BikeForegroundService.ACTION_STOP_RIDE)

    private fun BikeRideInfo.status() = when {
        rideState != RideState.Riding -> RideStatus.Idle
        isPaused -> RideStatus.Paused
        ridePath.isEmpty() -> RideStatus.AcquiringGps
        else -> RideStatus.Riding
    }
}
