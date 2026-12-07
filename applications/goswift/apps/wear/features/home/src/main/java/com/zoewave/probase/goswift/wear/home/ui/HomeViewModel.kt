package com.zoewave.probase.goswift.wear.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.exp
import kotlin.math.ln

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val healthRepository: HealthRepository,
    private val hydrationRepository: HydrationRepository,
    private val nutritionRepository: NutritionRepository,
    private val shotRepository: ShotRepository
) : ViewModel() {

    private val halfLifeHours = 5.0
    private val decayConstant = ln(2.0) / halfLifeHours

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val healthDataFlow = refreshTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            flow {
                val now = Instant.now()
                val yesterday = now.minus(24, ChronoUnit.HOURS)
                val sleepResult = healthRepository.getSleepSessions(yesterday, now)
                val activityResult = healthRepository.getDailyActivitySummary(yesterday, now)
                
                val totalSleepMillis = if (sleepResult is HealthDataResult.Success) {
                    sleepResult.data.sumOf { it.totalDuration.toMillis() }
                } else 0L

                val totalExerciseMinutes = if (activityResult is HealthDataResult.Success) {
                    (activityResult.data.activeCaloriesKcal * 0.1).toInt() // rough proxy
                } else 0
                
                val hydrationRecords = hydrationRepository.getHydrationRecords(yesterday, now)
                val totalHydrationLiters = hydrationRecords.sumOf { it.volume.inLiters }
                
                val nutritionRecords = nutritionRepository.getNutritionRecords(yesterday, now)
                val totalCalories = nutritionRecords.sumOf { it.energy?.inKilocalories ?: 0.0 }.toInt()

                emit(Triple(
                    Pair(totalSleepMillis, totalExerciseMinutes),
                    totalHydrationLiters,
                    totalCalories
                ))
            }
        }

    val uiState: StateFlow<HomeUiState> = combine(
        shotRepository.getAllShots(),
        healthDataFlow
    ) { shots, healthData ->
        val now = Instant.now()
        val remainingCaffeine = calculateRemainingCaffeine(shots, now)

        val (sleepAndExercise, hydration, calories) = healthData
        val (sleep, exercise) = sleepAndExercise

        val hours = sleep / (1000 * 60 * 60)
        val mins = (sleep / (1000 * 60)) % 60

        HomeUiState.Success(
            currentCaffeineMg = remainingCaffeine.toInt(),
            nextDoseRecommendation = "Optimal Range",
            sleepQualityImpact = "Steady Baseline",
            sleepDuration = "${hours}h ${mins}m",
            exerciseMinutes = exercise,
            hydrationProgress = hydration / 2.0, // arbitrary goal
            caloriesIntake = calories.toDouble()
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

    private fun calculateRemainingCaffeine(shots: List<CaffeineShot>, now: Instant): Double {
        var totalRemaining = 0.0
        for (shot in shots) {
            val shotTime = Instant.ofEpochMilli(shot.timestamp)
            if (shotTime.isBefore(now)) {
                val hoursElapsed = Duration.between(shotTime, now).toMillis() / (1000.0 * 60 * 60)
                val remainingFromShot = shot.mg * exp(-decayConstant * hoursElapsed)
                if (remainingFromShot > 1.0) { // Negligible cutoff
                    totalRemaining += remainingFromShot
                }
            }
        }
        return totalRemaining
    }
}
