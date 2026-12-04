package com.zoewave.probase.goswift.mobile.healthsync.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class HealthSyncUiState(
    val isSdkAvailable: Boolean = false,
    val isGranted: Boolean = false,
    val latestHeartRateBpm: Long? = null,
    val latestHrvMs: Double? = null,
    val totalSleepMinutes: Long? = null,
    val deepSleepMinutes: Long? = null,
    val remSleepMinutes: Long? = null,
    val activeCalories: Long? = null,
    val stepCount: Long? = null,
    val backgroundPollingEnabled: Boolean = true,
    val isLoading: Boolean = true
)

@HiltViewModel
class HealthSyncViewModel @Inject constructor(
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HealthSyncUiState())
    val uiState: StateFlow<HealthSyncUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            healthRepository.permissionState.collect { permissionState ->
                val isAvailable = permissionState.availability == HealthConnectAvailability.AVAILABLE
                val isGranted = permissionState.isCoreSyncAuthorized

                _uiState.update {
                    it.copy(
                        isSdkAvailable = isAvailable,
                        isGranted = isGranted
                    )
                }

                if (isAvailable && isGranted) {
                    loadRealHealthData()
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestHeartRateBpm = null,
                            latestHrvMs = null,
                            totalSleepMinutes = null,
                            activeCalories = null,
                            stepCount = null
                        )
                    }
                }
            }
        }
    }

    fun toggleBackgroundPolling(enabled: Boolean) {
        _uiState.update { it.copy(backgroundPollingEnabled = enabled) }
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            healthRepository.refreshPermissionState()
        }
    }

    private suspend fun loadRealHealthData() {
        _uiState.update { it.copy(isLoading = true) }

        val now = Instant.now()
        val startOf24h = now.minus(24, ChronoUnit.HOURS)

        val hrResult = healthRepository.getHeartRateSamples(startOf24h, now)
        val hrvResult = healthRepository.getHrvSamples(startOf24h, now)
        val sleepResult = healthRepository.getSleepSessions(startOf24h, now)
        val activityResult = healthRepository.getDailyActivitySummary(startOf24h, now)

        val latestHr = if (hrResult is HealthDataResult.Success) {
            hrResult.data.maxByOrNull { it.timestamp }?.beatsPerMinute
        } else null

        val latestHrv = if (hrvResult is HealthDataResult.Success) {
            hrvResult.data.maxByOrNull { it.timestamp }?.rmssdMillis
        } else null

        val totalSleep = if (sleepResult is HealthDataResult.Success) {
            sleepResult.data.sumOf { it.totalDuration.toMinutes() }.takeIf { it > 0 }
        } else null

        val (steps, calories) = if (activityResult is HealthDataResult.Success) {
            activityResult.data.totalSteps to activityResult.data.activeCaloriesKcal.toLong()
        } else null to null

        _uiState.update {
            it.copy(
                latestHeartRateBpm = latestHr,
                latestHrvMs = latestHrv,
                totalSleepMinutes = totalSleep,
                stepCount = steps,
                activeCalories = calories,
                isLoading = false
            )
        }
    }
}
