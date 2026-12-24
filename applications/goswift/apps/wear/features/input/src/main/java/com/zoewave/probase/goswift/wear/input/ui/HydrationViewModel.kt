package com.zoewave.probase.goswift.wear.input.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HydrationViewModel private constructor(
    private val hydrationRepository: HydrationRepository,
    private val shotRepository: ShotRepository,
    private val decayEngine: CaffeineDecayEngine,
    private val preferencesRepository: PreferencesRepository,
    private val clock: Clock
) : ViewModel() {

    @Inject
    constructor(
        hydrationRepository: HydrationRepository,
        shotRepository: ShotRepository,
        decayEngine: CaffeineDecayEngine,
        preferencesRepository: PreferencesRepository
    ) : this(
        hydrationRepository = hydrationRepository,
        shotRepository = shotRepository,
        decayEngine = decayEngine,
        preferencesRepository = preferencesRepository,
        clock = Clock.systemDefaultZone()
    )

    internal constructor(
        hydrationRepository: HydrationRepository,
        shotRepository: ShotRepository,
        decayEngine: CaffeineDecayEngine,
        preferencesRepository: PreferencesRepository,
        fixedClock: Clock,
        @Suppress("UNUSED_PARAMETER") testMarker: Boolean = true
    ) : this(
        hydrationRepository = hydrationRepository,
        shotRepository = shotRepository,
        decayEngine = decayEngine,
        preferencesRepository = preferencesRepository,
        clock = fixedClock
    )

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
        val now = clock.instant()
        val startOfDay = LocalDate.now(clock).atStartOfDay(clock.zone).toInstant()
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
        val now = clock.instant()
        val baseTargetMl = preferencesRepository.hydrationTargetMl.first().coerceIn(1500, 4000)
        val halfLifeHours = preferencesRepository.halfLifeHours.first().coerceIn(1.0, 24.0)

        val records = shotRepository.getAllShots().first().map { shot ->
            CaffeineIntakeRecord(
                id = shot.id,
                timestamp = Instant.ofEpochMilli(shot.timestamp),
                amountMg = shot.mg.toDouble(),
                sourceName = shot.sourceName,
                isPlanned = shot.isPlanned
            )
        }
        val config = PharmacokineticConfig(
            halfLife = Duration.ofMillis((halfLifeHours * 3_600_000.0).toLong())
        )
        val currentCaffeineMg = decayEngine.calculateRemainingMg(
            records = records,
            evaluationTime = now,
            config = config,
            includePlanned = false
        )

        // Base user goal + 0.25 L per 100 mg estimated remaining caffeine
        val targetLiters = (baseTargetMl / 1000.0) + (currentCaffeineMg / 100.0) * 0.25
        emit(targetLiters)
    }

    private data class DailyData(val total: Double, val logs: List<HydrationLog>)

    fun quickLogWater(liters: Double, onComplete: () -> Unit = {}) {
        if (liters <= 0.0) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                hydrationRepository.addHydrationRecord(liters, clock.instant())
            }
            refreshTrigger.tryEmit(Unit)
            onComplete()
        }
    }

    fun onEvent(event: HydrationUiEvent) {
        when (event) {
            is HydrationUiEvent.AddWater -> {
                quickLogWater(event.liters)
            }
            HydrationUiEvent.Refresh -> {
                refreshTrigger.tryEmit(Unit)
            }
        }
    }
}
