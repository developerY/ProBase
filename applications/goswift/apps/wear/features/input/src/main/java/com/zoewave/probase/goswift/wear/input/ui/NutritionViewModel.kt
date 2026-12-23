package com.zoewave.probase.goswift.wear.input.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class NutritionViewModel private constructor(
    private val nutritionRepository: NutritionRepository,
    private val clock: Clock
) : ViewModel() {

    @Inject
    constructor(nutritionRepository: NutritionRepository) : this(
        nutritionRepository = nutritionRepository,
        clock = Clock.systemDefaultZone()
    )

    internal constructor(
        nutritionRepository: NutritionRepository,
        fixedClock: Clock,
        @Suppress("UNUSED_PARAMETER") testMarker: Boolean = true
    ) : this(
        nutritionRepository = nutritionRepository,
        clock = fixedClock
    )

    private val refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<NutritionUiState> = refreshTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            getDailyNutritionFlow()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NutritionUiState.Loading
        )

    private fun getDailyNutritionFlow() = flow {
        val now = clock.instant()
        val startOfDay = LocalDate.now(clock).atStartOfDay(clock.zone).toInstant()
        val records = nutritionRepository.getNutritionRecords(startOfDay, now)

        val logs = records
            .filter { record ->
                val kcal = record.energy?.inKilocalories ?: 0.0
                kcal > 0.0 || record.caffeine == null
            }
            .map {
                MealLog(
                    id = it.metadata.id,
                    name = it.name ?: "Logged Meal",
                    calories = it.energy?.inKilocalories ?: 0.0,
                    timestamp = it.startTime.toEpochMilli()
                )
            }
            .sortedByDescending { it.timestamp }

        emit(NutritionUiState.Success(logs.sumOf { it.calories }, logs))
    }

    fun quickLogMeal(name: String, calories: Double, onComplete: () -> Unit = {}) {
        if (calories <= 0.0) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                nutritionRepository.addNutritionRecord(name, calories, clock.instant())
            }
            refreshTrigger.tryEmit(Unit)
            onComplete()
        }
    }

    fun onEvent(event: NutritionUiEvent) {
        when (event) {
            is NutritionUiEvent.AddMeal -> {
                quickLogMeal(event.name, event.calories)
            }
            NutritionUiEvent.Refresh -> {
                refreshTrigger.tryEmit(Unit)
            }
        }
    }
}
