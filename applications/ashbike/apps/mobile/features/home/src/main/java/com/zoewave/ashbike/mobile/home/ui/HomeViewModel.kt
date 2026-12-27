package com.zoewave.ashbike.mobile.home.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.ashbike.data.repository.bike.BikeRepository
import com.zoewave.ashbike.data.usecases.WeatherUseCase
import com.zoewave.ashbike.model.bike.BikeRideInfo
import com.zoewave.ashbike.model.bike.LocationEnergyLevel
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.features.main.navigation.AshBikeDestination
import com.zoewave.probase.ashbike.features.main.service.BikeForegroundService
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import com.zoewave.probase.core.model.weather.BikeWeatherInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// 1. Define the Side Effects (One-time events sent to UI)

@HiltViewModel
class HomeViewModel @Inject constructor(
    val bikeServiceManager: BikeServiceManager, // <--- Injected Manager
    private val weatherUseCase: WeatherUseCase, // Inject WeatherUseCase here
    private val appSettingsRepository: AppSettingsRepository,
    private val bikeRepository: BikeRepository
) : ViewModel() {

    // (Channel is better than SharedFlow for navigation because it buffers
    // the event if the UI isn't ready to receive it immediately)
    private val _navigationChannel = Channel<AshBikeDestination>()
    val navigationChannel = _navigationChannel.receiveAsFlow()

    // 2. Create a Channel for Side Effects
    // Channels are perfect for one-off events (navigation, toasts)
    // --- Side Effects & Navigation ---
    private val _effects = Channel<BikeSideEffect>()
    val effects = _effects.receiveAsFlow()

    // --- Navigation Channel ---
    private val _navigateTo = MutableSharedFlow<String>()
    val navigateTo: SharedFlow<String> = _navigateTo.asSharedFlow()

    // --- State exposed to the UI ---
    // --- State ---
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.WaitingForGps)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // --- In-memory UI-only override for total distance ---
    private val _uiPathDistance = MutableStateFlow<Float?>(null)

    // 2) One‐shot weather at ride start (null until we fetch it)
    private val _weatherInfo = MutableStateFlow<BikeWeatherInfo?>(null)

    // 1. ADD THIS NEW STATE FLOW FOR THE DIALOG
    private val _showSetDistanceDialog = MutableStateFlow(false)

    // 1. ADD THIS NEW STATE FLOW FOR THE DIALOG
    private val _showGpsCountdownFlow = MutableStateFlow(true)

    // A temporary data holder class to make the logic cleaner
    data class CombinedData(
        val rideInfo: BikeRideInfo,
        val totalDistance: Float?,
        val weather: BikeWeatherInfo?,
        val showDialog: Boolean,
        val showGpsCountdown: Boolean,
        val gpsAccuracy: LocationEnergyLevel,
        val gear: Int
    )

    init {
        observeBikeData()
        fetchWeatherForDashboard()
    }

    private fun observeBikeData() {
        Log.d("BikeViewModel", "observeServiceData called.")
        viewModelScope.launch {
            Log.d("BikeViewModel", "Starting to collect from service.rideInfo.")


            // 1. Group the UI Flags (Reduces 3 flows -> 1 flow)
            val uiFlagsFlow = combine(
                _showSetDistanceDialog,
                _showGpsCountdownFlow,
                _uiPathDistance
            ) { showDialog, showCountdown, distance ->
                Triple(showDialog, showCountdown, distance)
            }

            // combine() takes at most five typed flows
            combine(
                bikeRepository.rideInfo, // <--- Uses Repo Data (25.0 from Simulator) // bikeServiceManager.rideInfo.sample(1000L), // <--- Use Manager Flow
                _weatherInfo,
                appSettingsRepository.gpsAccuracyFlow,
                bikeRepository.currentGear,
                uiFlagsFlow     // The grouped UI flags
            ) { rideInfo, weather, gpsAccuracy, gear, uiFlags ->


                // Unpack the helper objects
                val (showDialog, showCountdown, totalDistance) = uiFlags
                CombinedData(
                    rideInfo = rideInfo, // <--- USE THE HACKED DATA HERE,
                    totalDistance,
                    weather,
                    showDialog,
                    showCountdown,
                    gpsAccuracy,
                    gear = gear
                )
            }
                // 2. MAP: This block's job is to transform the raw data into the final UI State.
                //    Crucially, its return type is declared as the supertype, 'HomeUiState'.
                .map<CombinedData, HomeUiState> { data ->
                    // Log inside the map lambda
                    // Log.d("BikeViewModel_DEBUG", "Map lambda. Input CombinedData: $data.")
                    val stateToEmit = HomeUiState.Success(
                        bikeData = data.rideInfo.copy(
                            totalTripDistance = data.totalDistance,
                            bikeWeatherInfo = data.weather
                        ),
                        showSetDistanceDialog = data.showDialog,
                        showGpsCountdown = data.showGpsCountdown,
                        locationEnergyLevel = data.gpsAccuracy, // <<< USE data.gpsAccuracy HERE
                        gear = data.gear
                    )
                    stateToEmit
                }
                // 3. CATCH: This now works perfectly, because the flow is of type Flow<HomeUiState>.
                .catch { e ->
                    Log.e(
                        "BikeViewModel_DEBUG",
                        "Error in UI state flow: ${e.message}",
                        e
                    ) // Added _DEBUG to tag
                    emit(HomeUiState.Error(e.localizedMessage ?: "Service error"))
                }
                .collect { state ->
                    _uiState.value = state
                }
        }

    }


    private fun fetchWeatherForDashboard() {
        // Prevent re-fetching
        if (_weatherInfo.value != null) return

        viewModelScope.launch {
            // Use Manager to get location safely
            try {
                // We wait for the first valid location from the service manager
                val rideInfo = bikeServiceManager.rideInfo.first { it.location != null }
                val location = rideInfo.location ?: return@launch

                _weatherInfo.value = weatherUseCase(location.latitude, location.longitude)
                Log.d("BikeViewModel", "Weather fetched successfully.")
            } catch (e: Exception) {
                Log.e("BikeViewModel", "Error fetching weather", e)
            }
        }
    }

    // The context parameter is now gone!
    fun onEvent(event: HomeEvent) {
        // This function's only job is to update the raw "source of truth" StateFlows.
        // The `combine` block in `observeServiceData` will automatically react to these
        // changes and produce the new, correct UI state.
        // Ensure this when statement is exhaustive by covering all event types
        // defined in the HomeEvent sealed class.
        when (event) {
            is HomeEvent.SetTotalDistance -> {
                _uiPathDistance.value = event.distanceKm
                // Hide the dialog when the user confirms a new distance
                _showSetDistanceDialog.value = false
            }

            HomeEvent.StartRide -> bikeServiceManager.sendCommand(BikeForegroundService.ACTION_START_RIDE)
            HomeEvent.StopRide -> {
                bikeServiceManager.sendCommand(BikeForegroundService.ACTION_STOP_RIDE)
                _uiPathDistance.value = null
            }

            HomeEvent.OnBikeClick -> {
                // The user clicked the bike icon, so we need to show the dialog.
                _showSetDistanceDialog.value = true
            }

            HomeEvent.DismissSetDistanceDialog -> {
                // The user dismissed the dialog, so we need to hide it.
                _showSetDistanceDialog.value = false
            }

            // The UI intercepts this event directly (in the eventHandler), so the VM ignores it.
            // ✅ 2. Handle the event here
            is HomeEvent.NavigateToSettingsRequested -> {
                Log.d("BikeViewModel", "Handling Nav Request for: ${event.cardKey}")

                // You can do logic here! (e.g. Analytics.log("Settings Clicked"))

                viewModelScope.launch {
                    // Send the Type-Safe Object
                    _navigationChannel.send(
                        AshBikeDestination.Settings(sectionToExpand = event.cardKey)
                    )
                }
            }


        }
    }

}
