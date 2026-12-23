package com.zoewave.probase.goswift.mobile.healthsync.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.data.health.SleepStageType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class HealthSyncUiState(
    val sdkAvailability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val isSdkAvailable: Boolean = false,
    val isGranted: Boolean = false,
    val hasPartialGrant: Boolean = false,
    val grantedPermissionCount: Int = 0,
    val requiredPermissionCount: Int = 0,
    val requiredPermissions: Set<String> = emptySet(),
    val isWriteBackAuthorized: Boolean = false,
    val latestHeartRateBpm: Long? = null,
    val latestHrvMs: Double? = null,
    val totalSleepMinutes: Long? = null,
    val deepSleepMinutes: Long? = null,
    val remSleepMinutes: Long? = null,
    val sleepSourcePackage: String? = null,
    val stepCount: Long? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class HealthSyncViewModel private constructor(
    private val healthRepository: HealthRepository,
    private val clock: Clock
) : ViewModel() {

    @Inject
    constructor(healthRepository: HealthRepository) : this(
        healthRepository = healthRepository,
        clock = Clock.systemDefaultZone()
    )

    internal constructor(
        healthRepository: HealthRepository,
        fixedClock: Clock,
        @Suppress("UNUSED_PARAMETER") testMarker: Boolean = true
    ) : this(healthRepository, fixedClock)

    private val _uiState = MutableStateFlow(HealthSyncUiState())
    val uiState: StateFlow<HealthSyncUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                healthRepository.refreshPermissionState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Keep initial state Flow emission if unstubbed or unavailable
            }
        }

        viewModelScope.launch {
            healthRepository.permissionState.collect { permissionState ->
                val isAvailable = permissionState.availability == HealthConnectAvailability.AVAILABLE
                val requiredSet = permissionState.requiredCorePermissions.ifEmpty {
                    try {
                        healthRepository.buildSafePermissionRequestSet()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        emptySet()
                    }
                }
                val grantedRequired = if (requiredSet.isNotEmpty()) {
                    permissionState.grantedPermissions.intersect(requiredSet)
                } else {
                    permissionState.grantedPermissions
                }
                val isFullyGranted = permissionState.isCoreSyncAuthorized
                val hasAnyGranted = isFullyGranted || grantedRequired.isNotEmpty()
                val writeAuthorized = permissionState.grantedPermissions.any {
                    it.contains("WRITE_NUTRITION") || it.contains("WRITE_HYDRATION")
                }

                _uiState.update {
                    it.copy(
                        sdkAvailability = permissionState.availability,
                        isSdkAvailable = isAvailable,
                        isGranted = isFullyGranted,
                        hasPartialGrant = !isFullyGranted && grantedRequired.isNotEmpty(),
                        grantedPermissionCount = grantedRequired.size,
                        requiredPermissionCount = requiredSet.size,
                        requiredPermissions = requiredSet,
                        isWriteBackAuthorized = isFullyGranted || writeAuthorized
                    )
                }

                if (isAvailable && hasAnyGranted) {
                    loadRealHealthData()
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestHeartRateBpm = null,
                            latestHrvMs = null,
                            totalSleepMinutes = null,
                            deepSleepMinutes = null,
                            remSleepMinutes = null,
                            sleepSourcePackage = null,
                            stepCount = null
                        )
                    }
                }
            }
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            try {
                healthRepository.refreshPermissionState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun revokePermissions() {
        viewModelScope.launch {
            try {
                healthRepository.revokeAllHealthPermissions()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ignore errors during revocation
            }
        }
    }

    private suspend fun loadRealHealthData() {
        _uiState.update { it.copy(isLoading = true) }

        val now = clock.instant()
        val startOf24h = now.minus(24, ChronoUnit.HOURS)
        val startOfToday = LocalDate.now(clock).atStartOfDay(clock.zone).toInstant()

        val hrResult = healthRepository.getHeartRateSamples(startOf24h, now)
        val hrvResult = healthRepository.getHrvSamples(startOf24h, now)
        val sleepResult = healthRepository.getSleepSessions(startOf24h, now)
        val activityResult = healthRepository.getDailyActivitySummary(startOfToday, now)

        val latestHr = if (hrResult is HealthDataResult.Success) {
            hrResult.data.maxByOrNull { it.timestamp }?.beatsPerMinute
        } else null

        val latestHrv = if (hrvResult is HealthDataResult.Success) {
            hrvResult.data.maxByOrNull { it.timestamp }?.rmssdMillis
        } else null

        val sleepSessions = (sleepResult as? HealthDataResult.Success)?.data.orEmpty()
        val totalSleep = sleepSessions.sumOf { it.totalDuration.toMinutes() }.takeIf { it > 0L }
        val deepSleep = sleepSessions
            .sumOf { (it.stagesSummary[SleepStageType.DEEP] ?: Duration.ZERO).toMinutes() }
            .takeIf { it > 0L }
        val remSleep = sleepSessions
            .sumOf { (it.stagesSummary[SleepStageType.REM] ?: Duration.ZERO).toMinutes() }
            .takeIf { it > 0L }
        val sleepSource = sleepSessions.maxByOrNull { it.endTime }?.sourceAppPackage

        val steps = if (activityResult is HealthDataResult.Success) {
            activityResult.data.totalSteps
        } else null

        _uiState.update {
            it.copy(
                latestHeartRateBpm = latestHr,
                latestHrvMs = latestHrv,
                totalSleepMinutes = totalSleep,
                deepSleepMinutes = deepSleep,
                remSleepMinutes = remSleep,
                sleepSourcePackage = sleepSource,
                stepCount = steps,
                isLoading = false
            )
        }
    }
}
