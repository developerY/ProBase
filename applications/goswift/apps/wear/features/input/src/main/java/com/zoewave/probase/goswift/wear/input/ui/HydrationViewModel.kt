package com.zoewave.probase.goswift.wear.input.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.ShotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.pow

@HiltViewModel
class HydrationViewModel @Inject constructor(
    private val hydrationRepository: HydrationRepository,
    private val shotRepository: ShotRepository,
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HydrationUiState> = refreshTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                getDailyHydrationFlow(),
                calculateTargetFlow()
            ) { dailyData, target ->
                HydrationUiState.Success(
                    dailyTotalLiters = dailyData.total,
                    targetLiters = target,
                    recentLogs = dailyData.logs
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HydrationUiState.Loading
        )

    private fun getDailyHydrationFlow() = flow {
        val now = Instant.now()
        val startOfDay = now.truncatedTo(ChronoUnit.DAYS)
        val records = hydrationRepository.getHydrationRecords(startOfDay, now)
        
        val logs = records.map { 
            HydrationLog(
                id = it.metadata.id,
                amountLiters = it.volume.inLiters,
                timestamp = it.startTime.toEpochMilli()
            )
        }.sortedByDescending { it.timestamp }
        
        emit(DailyData(logs.sumOf { it.amountLiters }, logs))
    }

    private fun calculateTargetFlow() = flow {
        // Base target 2.0L
        // + 0.5L for every 30m exercise
        // + 0.25L for every 100mg active caffeine
        val now = Instant.now()
        val startOfDay = now.truncatedTo(ChronoUnit.DAYS)
        
        val activityResult = healthRepository.getDailyActivitySummary(startOfDay, now)
        val exerciseMinutes = if (activityResult is HealthDataResult.Success) {
            (activityResult.data.activeCaloriesKcal * 0.1).toLong() // rough proxy
        } else 0L
        
        val shots = shotRepository.getAllShots().first()
        val currentTime = System.currentTimeMillis()
        val currentCaffeine = shots.sumOf { shot ->
            val hoursPassed = (currentTime - shot.timestamp).toDouble() / 3_600_000.0
            if (hoursPassed < 0) 0.0 else shot.mg * (0.5).pow(hoursPassed / 5.0)
        }
        
        var target = 2.0
        target += (exerciseMinutes / 30.0) * 0.5
        target += (currentCaffeine / 100.0) * 0.25
        
        emit(target)
    }

    private data class DailyData(val total: Double, val logs: List<HydrationLog>)

    fun onEvent(event: HydrationUiEvent) {
        when (event) {
            is HydrationUiEvent.AddWater -> {
                viewModelScope.launch {
                    hydrationRepository.addHydrationRecord(event.liters, Instant.now())
                    refreshTrigger.emit(Unit)
                }
            }
            HydrationUiEvent.Refresh -> {
                viewModelScope.launch {
                    refreshTrigger.emit(Unit)
                }
            }
        }
    }
}
