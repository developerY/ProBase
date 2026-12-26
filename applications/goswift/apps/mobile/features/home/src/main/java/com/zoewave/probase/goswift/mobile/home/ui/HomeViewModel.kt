package com.zoewave.probase.goswift.mobile.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class HomeViewModel private constructor(
    private val decayEngine: CaffeineDecayEngine,
    private val shotRepository: ShotRepository,
    private val preferencesRepository: PreferencesRepository,
    private val healthRepository: HealthRepository?,
    private val hydrationRepository: HydrationRepository?,
    private val nutritionRepository: NutritionRepository?,
    @Suppress("UNUSED_PARAMETER") constructorTag: Int
) : ViewModel() {

    @Inject
    constructor(
        decayEngine: CaffeineDecayEngine,
        shotRepository: ShotRepository,
        preferencesRepository: PreferencesRepository,
        healthRepository: HealthRepository,
        hydrationRepository: HydrationRepository,
        nutritionRepository: NutritionRepository
    ) : this(
        decayEngine = decayEngine,
        shotRepository = shotRepository,
        preferencesRepository = preferencesRepository,
        healthRepository = healthRepository,
        hydrationRepository = hydrationRepository,
        nutritionRepository = nutritionRepository,
        constructorTag = 0
    )

    constructor(
        decayEngine: CaffeineDecayEngine,
        shotRepository: ShotRepository,
        preferencesRepository: PreferencesRepository
    ) : this(
        decayEngine = decayEngine,
        shotRepository = shotRepository,
        preferencesRepository = preferencesRepository,
        healthRepository = null,
        hydrationRepository = null,
        nutritionRepository = null,
        constructorTag = 1
    )

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    /** Bumped by [refreshEstimate] so the decay estimate is re-evaluated as time passes. */
    private val estimateRefresh = MutableStateFlow(0)
    internal var clock: Clock = Clock.systemUTC()

    private data class PkPrefs(
        val limitMg: Double,
        val halfLifeHours: Double,
        val sleepThresholdMg: Double,
        val microdoseQuantumMg: Double,
        val hydrationTargetMl: Int,
        val disclaimerAccepted: Boolean
    )

    init {
        observeCaffeineAndPreferences()
        observeHealthAndHydration()
    }

    private fun observeCaffeineAndPreferences() {
        viewModelScope.launch {
            val pkFlow = combine(
                preferencesRepository.dailyLimitMg,
                preferencesRepository.halfLifeHours,
                preferencesRepository.sleepThresholdMg
            ) { limit, halfLife, sleepThreshold ->
                Triple(limit, halfLife, sleepThreshold)
            }

            val extraPrefsFlow = combine(
                preferencesRepository.microdoseQuantumMg,
                preferencesRepository.hydrationTargetMl,
                preferencesRepository.disclaimerAccepted
            ) { quantum, hydrationTarget, disclaimer ->
                Triple(quantum, hydrationTarget, disclaimer)
            }

            val allPrefsFlow = combine(pkFlow, extraPrefsFlow) { pk, extra ->
                PkPrefs(
                    limitMg = pk.first,
                    halfLifeHours = pk.second,
                    sleepThresholdMg = pk.third,
                    microdoseQuantumMg = extra.first,
                    hydrationTargetMl = extra.second,
                    disclaimerAccepted = extra.third
                )
            }

            combine(
                shotRepository.getAllShots(),
                allPrefsFlow,
                estimateRefresh
            ) { shots, prefs, _ ->
                val evalTime = clock.instant()
                val zoneId = ZoneId.systemDefault()
                val records = shots.map { shot ->
                    CaffeineIntakeRecord(
                        id = shot.id,
                        timestamp = Instant.ofEpochMilli(shot.timestamp),
                        amountMg = shot.mg.toDouble(),
                        sourceName = shot.sourceName,
                        isPlanned = shot.isPlanned
                    )
                }

                val config = PharmacokineticConfig(
                    halfLife = Duration.ofMinutes((prefs.halfLifeHours * 60.0).toLong().coerceAtLeast(1L)),
                    dailyLimitMg = prefs.limitMg,
                    sleepThresholdMg = prefs.sleepThresholdMg
                )

                val snapshot = decayEngine.evaluateSnapshot(
                    records = records,
                    evaluationTime = evalTime,
                    userZoneId = zoneId,
                    config = config
                )

                val sleepReadyInstant = snapshot.estimatedSleepReadyInstant
                val sleepLabel = if (sleepReadyInstant == null || !sleepReadyInstant.isAfter(evalTime)) {
                    "Below ${prefs.sleepThresholdMg.toInt()} mg now"
                } else {
                    "~${sleepReadyInstant.atZone(zoneId).format(timeFormatter)}"
                }

                Triple(snapshot, prefs, sleepLabel)
            }.collect { (snapshot, prefs, sleepLabel) ->
                _uiState.update { current ->
                    current.copy(
                        remainingMg = snapshot.estimatedRemainingMg,
                        timelineSeries = snapshot.timelineSeries,
                        evaluatedAt = snapshot.evaluatedAt,
                        dailyConsumedMg = snapshot.dailyConsumedMg,
                        limitMg = prefs.limitMg,
                        halfLifeHours = prefs.halfLifeHours,
                        sleepThresholdMg = prefs.sleepThresholdMg,
                        microdoseQuantumMg = prefs.microdoseQuantumMg,
                        hydrationTargetMl = prefs.hydrationTargetMl,
                        disclaimerAccepted = prefs.disclaimerAccepted,
                        sleepReadyLabel = sleepLabel
                    )
                }
            }
        }
    }

    private fun observeHealthAndHydration() {
        hydrationRepository?.let { hydration ->
            viewModelScope.launch {
                // Also emits when a watch log arrives
                hydration.observeLocalLogCount().collect {
                    val waterMl = todayWaterMl()
                    _uiState.update { it.copy(hydrationMl = waterMl) }
                }
            }
        }
        val repo = healthRepository ?: return
        viewModelScope.launch {
            repo.refreshPermissionState()
            repo.permissionState.collect { permState ->
                val authorized = permState.availability == HealthConnectAvailability.AVAILABLE &&
                    permState.isCoreSyncAuthorized
                _uiState.update { it.copy(isHealthConnectAuthorized = authorized) }
                refreshHealthTelemetry(authorized)
            }
        }
    }

    fun refreshEstimate() = estimateRefresh.update { it + 1 }

    fun refreshTelemetry() {
        viewModelScope.launch {
            val state = healthRepository?.refreshPermissionState()
            val authorized = state != null &&
                state.availability == HealthConnectAvailability.AVAILABLE &&
                state.isCoreSyncAuthorized
            refreshHealthTelemetry(authorized)
        }
    }

    private suspend fun refreshHealthTelemetry(authorized: Boolean) {
        val now = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val startOfToday = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        val startOf24h = now.minus(24, ChronoUnit.HOURS)

        val waterMl = todayWaterMl()

        if (!authorized || healthRepository == null) {
            _uiState.update {
                it.copy(
                    heartRateBpm = null,
                    hrvMs = null,
                    sleepDurationMinutes = null,
                    stepCount = null,
                    hydrationMl = waterMl
                )
            }
            return
        }

        val hrResult = healthRepository.getHeartRateSamples(startOf24h, now)
        val hrvResult = healthRepository.getHrvSamples(startOf24h, now)
        val sleepResult = healthRepository.getSleepSessions(startOf24h, now)
        val activityResult = healthRepository.getDailyActivitySummary(startOfToday, now)

        val latestHr = (hrResult as? HealthDataResult.Success)?.data
            ?.maxByOrNull { it.timestamp }?.beatsPerMinute
        val latestHrv = (hrvResult as? HealthDataResult.Success)?.data
            ?.maxByOrNull { it.timestamp }?.rmssdMillis
        val sleepMins = (sleepResult as? HealthDataResult.Success)?.data
            ?.sumOf { it.totalDuration.toMinutes() }?.takeIf { it > 0L }
        val steps = (activityResult as? HealthDataResult.Success)?.data?.totalSteps

        _uiState.update {
            it.copy(
                heartRateBpm = latestHr,
                hrvMs = latestHrv,
                sleepDurationMinutes = sleepMins,
                stepCount = steps,
                hydrationMl = waterMl
            )
        }
    }

    fun logIntake(amountMg: Double, sourceName: String = "Quick Log") {
        if (amountMg <= 0.0) return
        viewModelScope.launch {
            val now = Instant.now()
            shotRepository.addShot(
                CaffeineShot(
                    id = UUID.randomUUID().toString(),
                    mg = amountMg.toInt(),
                    timestamp = now.toEpochMilli(),
                    sourceName = sourceName,
                    isPlanned = false
                )
            )
            nutritionRepository?.addCaffeineRecord(
                amountMg = amountMg,
                sourceName = sourceName,
                timestamp = now
            )
        }
    }

    fun logWaterIntake(amountMl: Double) {
        if (amountMl <= 0.0) return
        viewModelScope.launch {
            hydrationRepository?.addHydrationRecord(
                volumeLiters = amountMl / 1000.0,
                timestamp = Instant.now()
            )
            val waterMl = todayWaterMl()
            _uiState.update { it.copy(hydrationMl = waterMl) }
        }
    }

    private suspend fun todayWaterMl(): Double {
        val zoneId = ZoneId.systemDefault()
        val startOfToday = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        return hydrationRepository
            ?.getHydrationRecords(startOfToday, Instant.now())
            ?.sumOf { it.volume.inMilliliters }
            ?: 0.0
    }

    fun dismissDisclaimer() {
        viewModelScope.launch {
            preferencesRepository.setDisclaimerAccepted(true)
        }
    }
}
