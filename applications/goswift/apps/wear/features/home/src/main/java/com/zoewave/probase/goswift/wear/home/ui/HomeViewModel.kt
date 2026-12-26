package com.zoewave.probase.goswift.wear.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class HomeViewModel private constructor(
    private val healthRepository: HealthRepository,
    private val hydrationRepository: HydrationRepository,
    private val nutritionRepository: NutritionRepository,
    private val shotRepository: ShotRepository,
    private val decayEngine: CaffeineDecayEngine,
    private val preferencesRepository: PreferencesRepository,
    private val clock: Clock
) : ViewModel() {

    @Inject
    constructor(
        healthRepository: HealthRepository,
        hydrationRepository: HydrationRepository,
        nutritionRepository: NutritionRepository,
        shotRepository: ShotRepository,
        decayEngine: CaffeineDecayEngine,
        preferencesRepository: PreferencesRepository
    ) : this(
        healthRepository = healthRepository,
        hydrationRepository = hydrationRepository,
        nutritionRepository = nutritionRepository,
        shotRepository = shotRepository,
        decayEngine = decayEngine,
        preferencesRepository = preferencesRepository,
        clock = Clock.systemDefaultZone()
    )

    internal constructor(
        healthRepository: HealthRepository,
        hydrationRepository: HydrationRepository,
        nutritionRepository: NutritionRepository,
        shotRepository: ShotRepository,
        decayEngine: CaffeineDecayEngine,
        preferencesRepository: PreferencesRepository,
        fixedClock: Clock,
        @Suppress("UNUSED_PARAMETER") testMarker: Boolean = true
    ) : this(
        healthRepository = healthRepository,
        hydrationRepository = hydrationRepository,
        nutritionRepository = nutritionRepository,
        shotRepository = shotRepository,
        decayEngine = decayEngine,
        preferencesRepository = preferencesRepository,
        clock = fixedClock
    )

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private data class WearHealthSnapshot(
        val totalSleepMillis: Long,
        val stepCount: Long?,
        val totalHydrationMl: Int,
        val totalCalories: Double
    )

    private data class WearPkPrefs(
        val dailyLimitMg: Double,
        val halfLifeHours: Double,
        val sleepThresholdMg: Double,
        val hydrationTargetMl: Int
    )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val healthDataFlow = merge(
        refreshTrigger.onStart { emit(Unit) },
        // Water or meals arrived from the phone
        hydrationRepository.observeLocalLogCount().drop(1).map { },
        nutritionRepository.observeLocalLogCount().drop(1).map { }
    )
        .flatMapLatest {
            flow {
                val now = clock.instant()
                val startOf24h = now.minus(24, ChronoUnit.HOURS)
                val startOfToday = LocalDate.now(clock).atStartOfDay(clock.zone).toInstant()

                val sleepResult = healthRepository.getSleepSessions(startOf24h, now)
                val activityResult = healthRepository.getDailyActivitySummary(startOfToday, now)

                val totalSleepMillis = if (sleepResult is HealthDataResult.Success) {
                    sleepResult.data.sumOf { it.totalDuration.toMillis() }
                } else 0L

                val steps = if (activityResult is HealthDataResult.Success) {
                    activityResult.data.totalSteps
                } else null

                val hydrationRecords = hydrationRepository.getHydrationRecords(startOfToday, now)
                val totalHydrationMl = (hydrationRecords.sumOf { it.volume.inLiters } * 1000.0).roundToInt()

                val nutritionRecords = nutritionRepository.getNutritionRecords(startOfToday, now)
                val totalCalories = nutritionRecords.sumOf { it.energy?.inKilocalories ?: 0.0 }

                emit(
                    WearHealthSnapshot(
                        totalSleepMillis = totalSleepMillis,
                        stepCount = steps,
                        totalHydrationMl = totalHydrationMl,
                        totalCalories = totalCalories
                    )
                )
            }
        }

    private val pkPrefsFlow = combine(
        preferencesRepository.dailyLimitMg,
        preferencesRepository.halfLifeHours,
        preferencesRepository.sleepThresholdMg,
        preferencesRepository.hydrationTargetMl
    ) { limit, halfLife, sleepThreshold, hydrationTarget ->
        WearPkPrefs(limit, halfLife, sleepThreshold, hydrationTarget)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        shotRepository.getAllShots(),
        pkPrefsFlow,
        healthDataFlow
    ) { shots, prefs, healthData ->
        val now = clock.instant()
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
            halfLife = Duration.ofMillis((prefs.halfLifeHours.coerceIn(1.0, 24.0) * 3_600_000.0).toLong()),
            dailyLimitMg = prefs.dailyLimitMg.coerceAtLeast(1.0),
            sleepThresholdMg = prefs.sleepThresholdMg.coerceAtLeast(1.0)
        )
        val snapshot = decayEngine.evaluateSnapshot(
            records = records,
            evaluationTime = now,
            config = config,
            userZoneId = clock.zone
        )

        val sleepDurationLabel = if (healthData.totalSleepMillis > 0L) {
            val hours = healthData.totalSleepMillis / (1000 * 60 * 60)
            val mins = (healthData.totalSleepMillis / (1000 * 60)) % 60
            "${hours}h ${mins}m"
        } else {
            "No data"
        }

        val sleepReadyLabel = snapshot.estimatedSleepReadyInstant?.let { readyAt ->
            if (!readyAt.isAfter(now)) {
                "Sleep ready"
            } else {
                "Sleep ~${readyAt.atZone(clock.zone).format(timeFormatter)}"
            }
        } ?: "Sleep ready"

        val safeHydrationTarget = prefs.hydrationTargetMl.coerceAtLeast(500)

        HomeUiState.Success(
            currentCaffeineMg = snapshot.estimatedRemainingMg.roundToInt(),
            dailyConsumedMg = snapshot.dailyConsumedMg.roundToInt(),
            dailyLimitMg = prefs.dailyLimitMg.roundToInt(),
            sleepReadyLabel = sleepReadyLabel,
            sleepDuration = sleepDurationLabel,
            stepCount = healthData.stepCount,
            hydrationMl = healthData.totalHydrationMl,
            hydrationTargetMl = safeHydrationTarget,
            hydrationProgress = (healthData.totalHydrationMl.toDouble() / safeHydrationTarget.toDouble()).coerceIn(0.0, 1.0),
            caloriesIntake = healthData.totalCalories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState.Loading
    )

    fun onEvent(event: HomeUiEvent) {
        when (event) {
            is HomeUiEvent.Refresh -> {
                refreshTrigger.tryEmit(Unit)
            }
        }
    }
}
