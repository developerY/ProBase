package com.zoewave.probase.goswift.mobile.nutrition.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.stats.LogAmount
import com.zoewave.probase.goswift.data.stats.dailyTotals
import com.zoewave.probase.goswift.data.stats.hourlyTotals
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val nutritionRepository: NutritionRepository
) : ViewModel() {

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<NutritionUiState> = merge(
        refreshTrigger.onStart { emit(Unit) },
        nutritionRepository.observeLocalLogCount().drop(1).map { } // a watch log arrived
    )
        .flatMapLatest {
            getDailyNutritionFlow()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NutritionUiState.Loading
        )

    private fun getDailyNutritionFlow() = flow {
        val now = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val startOfDay = today.atStartOfDay(zoneId).toInstant()
        val weekStart = today.minusDays(6).atStartOfDay(zoneId).toInstant()
        val records = nutritionRepository.getNutritionRecords(weekStart, now)

        val weekLogs = records
            .filter { (it.energy?.inKilocalories ?: 0.0) > 0.0 || it.caffeine == null }
            .map {
                MealLog(
                    id = it.metadata.clientRecordId ?: it.metadata.id,
                    name = it.name ?: "Meal",
                    calories = it.energy?.inKilocalories ?: 0.0,
                    timestamp = it.startTime.toEpochMilli()
                )
            }
            .sortedByDescending { it.timestamp }

        val logs = weekLogs.filter { it.timestamp >= startOfDay.toEpochMilli() }
        val amounts = weekLogs.map { LogAmount(Instant.ofEpochMilli(it.timestamp), it.calories) }

        emit(
            NutritionUiState.Success(
                dailyCalories = logs.sumOf { it.calories },
                recentMeals = logs,
                todayByHour = hourlyTotals(amounts, today, zoneId),
                weekTotals = dailyTotals(amounts, today, zoneId)
            )
        )
    }

    fun onEvent(event: NutritionUiEvent) {
        when (event) {
            is NutritionUiEvent.AddMeal -> {
                viewModelScope.launch {
                    nutritionRepository.addNutritionRecord(event.name, event.calories, Instant.now())
                    refreshTrigger.emit(Unit)
                }
            }
            NutritionUiEvent.Refresh -> {
                viewModelScope.launch {
                    refreshTrigger.emit(Unit)
                }
            }
        }
    }
}
