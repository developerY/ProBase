package com.zoewave.probase.ashbike.wear.features.rides.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.ashbike.data.usecases.WeatherUseCase
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.features.main.service.BikeForegroundService
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import com.zoewave.probase.core.model.weather.BikeWeatherInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.math.roundToInt

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data object NoLocation : WeatherUiState
    data object Unavailable : WeatherUiState
    data class Ready(val weather: WeatherState) : WeatherUiState
}

/** Sends the watch's position to OpenWeather, so [load] only runs when the rider opens the screen. */
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val serviceManager: BikeServiceManager,
    private val weatherUseCase: WeatherUseCase,
    private val settings: AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()
    private var loading: Job? = null

    fun load() {
        if (loading?.isActive == true) return
        _uiState.value = WeatherUiState.Loading
        loading = viewModelScope.launch {
            val position = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                serviceManager.rideInfo.mapNotNull { it.location }.first()
            }
            if (position == null) {
                _uiState.value = WeatherUiState.NoLocation
                return@launch
            }
            val weather = weatherUseCase(position.latitude, position.longitude, MAX_AGE_MS)
            val units = UnitSystem.fromSetting(settings.unitsFlow.first())
            _uiState.value = weather?.toUi(units)?.let(WeatherUiState::Ready) ?: WeatherUiState.Unavailable
        }
    }

    fun startRide() = serviceManager.sendCommand(BikeForegroundService.ACTION_START_RIDE)

    private companion object {
        const val LOCATION_TIMEOUT_MS = 20_000L
        const val MAX_AGE_MS = 10 * 60_000L
    }
}

internal fun BikeWeatherInfo.toUi(units: UnitSystem): WeatherState? {
    val celsius = temperature ?: return null
    val isMetric = units == UnitSystem.METRIC
    return WeatherState(
        condition = conditionText,
        temperature = (if (isMetric) celsius else celsius * 9 / 5 + 32).roundToInt(),
        windSpeed = units.speed(windSpeed.toFloat()),
        humidity = humidity,
        isMetric = isMetric
    )
}
