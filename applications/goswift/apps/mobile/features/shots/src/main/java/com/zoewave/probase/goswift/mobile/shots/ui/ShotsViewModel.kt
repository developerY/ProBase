package com.zoewave.probase.goswift.mobile.shots.ui

import kotlin.math.roundToInt
import com.zoewave.probase.goswift.data.caffeine.EveningCurfew
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineAdvisoryAiService
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.CaffeineIntakeRecord
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.PharmacokineticConfig
import com.zoewave.probase.goswift.data.caffeine.SanitizedCaffeineTrendPayload
import com.zoewave.probase.goswift.data.stats.LogAmount
import com.zoewave.probase.goswift.data.stats.dailyTotals
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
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
class ShotsViewModel private constructor(
    private val repository: ShotRepository,
    private val advisoryAiService: CaffeineAdvisoryAiService,
    preferencesRepository: PreferencesRepository?,
    private val decayEngine: CaffeineDecayEngine,
    private val nutritionRepository: NutritionRepository?,
    @Suppress("UNUSED_PARAMETER") constructorTag: Int
) : ViewModel() {

    @Inject
    constructor(
        repository: ShotRepository,
        advisoryAiService: CaffeineAdvisoryAiService,
        preferencesRepository: PreferencesRepository,
        decayEngine: CaffeineDecayEngine,
        nutritionRepository: NutritionRepository
    ) : this(
        repository = repository,
        advisoryAiService = advisoryAiService,
        preferencesRepository = preferencesRepository,
        decayEngine = decayEngine,
        nutritionRepository = nutritionRepository,
        constructorTag = 0
    )

    constructor(
        repository: ShotRepository,
        advisoryAiService: CaffeineAdvisoryAiService
    ) : this(
        repository = repository,
        advisoryAiService = advisoryAiService,
        preferencesRepository = null,
        decayEngine = DeterministicCaffeineDecayEngine(),
        nutritionRepository = null,
        constructorTag = 1
    )

    private data class SchedulePrefs(
        val limitMg: Double,
        val halfLifeHours: Double,
        val sleepThresholdMg: Double,
        val microdoseQuantumMg: Double,
        val aiEnabled: Boolean,
        val cloudConsent: Boolean,
        val curfewEnabled: Boolean
    )

    private val prefsFlow: Flow<SchedulePrefs> = if (preferencesRepository != null) {
        val pkFlow = combine(
            preferencesRepository.dailyLimitMg,
            preferencesRepository.halfLifeHours,
            preferencesRepository.sleepThresholdMg
        ) { limit, halfLife, sleepThreshold ->
            Triple(limit, halfLife, sleepThreshold)
        }
        val aiFlow = combine(
            preferencesRepository.microdoseQuantumMg,
            preferencesRepository.aiAdvisoryEnabled,
            preferencesRepository.cloudAiConsentGranted
        ) { quantum, aiEnabled, cloudConsent ->
            Triple(quantum, aiEnabled, cloudConsent)
        }
        combine(pkFlow, aiFlow, preferencesRepository.curfewEnabled) { pk, ai, curfewEnabled ->
            SchedulePrefs(
                limitMg = pk.first,
                halfLifeHours = pk.second,
                sleepThresholdMg = pk.third,
                microdoseQuantumMg = ai.first,
                aiEnabled = ai.second,
                cloudConsent = ai.third,
                curfewEnabled = curfewEnabled
            )
        }
    } else {
        flowOf(
            SchedulePrefs(
                limitMg = 400.0,
                halfLifeHours = 5.0,
                sleepThresholdMg = 50.0,
                microdoseQuantumMg = 15.0,
                aiEnabled = false,
                cloudConsent = false,
                curfewEnabled = false
            )
        )
    }

    /** Bumped by [refreshEstimate] so the decay estimate is re-evaluated as time passes. */
    private val estimateRefresh = MutableStateFlow(0)
    internal var clock: Clock = Clock.systemUTC()

    val uiState: StateFlow<ShotsUiState> = combine(
        repository.getAllShots(),
        prefsFlow,
        estimateRefresh
    ) { shots, prefs, _ ->
        val zoneId = ZoneId.systemDefault()
        val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a").withZone(zoneId)
        val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd • hh:mm a").withZone(zoneId)
        val monthDayFormatter = DateTimeFormatter.ofPattern("MMM dd")

        val evalTime = clock.instant()
        val today = LocalDate.now(zoneId)
        val yesterday = today.minusDays(1)

        val records = shots.map { shot ->
            CaffeineIntakeRecord(
                id = shot.id,
                timestamp = Instant.ofEpochMilli(shot.timestamp),
                amountMg = shot.mg.toDouble(),
                sourceName = shot.sourceName,
                isPlanned = shot.isPlanned
            )
        }

        val pkConfig = PharmacokineticConfig(
            halfLife = Duration.ofMinutes((prefs.halfLifeHours * 60.0).toLong().coerceAtLeast(1L)),
            dailyLimitMg = prefs.limitMg,
            sleepThresholdMg = prefs.sleepThresholdMg
        )

        val snapshot = decayEngine.evaluateSnapshot(
            records = records,
            evaluationTime = evalTime,
            userZoneId = zoneId,
            config = pkConfig
        )

        val todayShots = shots.filter { shot ->
            Instant.ofEpochMilli(shot.timestamp).atZone(zoneId).toLocalDate() >= today
        }

        fun curfewNote(shot: CaffeineShot): String? {
            if (!prefs.curfewEnabled) return null
            val drink = records.first { it.id == shot.id }
            val leftMg = EveningCurfew.mgOverThreshold(drink, records, pkConfig, zoneId, decayEngine) ?: return null
            return curfewNoteText(leftMg, pkConfig.sleepThresholdMg, drink.timestamp, zoneId)
        }

        fun mapDoseCard(shot: CaffeineShot, doseNum: Int, includeDate: Boolean = false): DoseCardItem {
            val instant = Instant.ofEpochMilli(shot.timestamp)
            val category = when {
                shot.isPlanned -> "PLANNED"
                shot.mg <= 25 -> "MICRODOSE"
                else -> "STANDARD DOSE"
            }
            return DoseCardItem(
                id = shot.id,
                doseNumber = doseNum,
                time = if (includeDate) dateTimeFormatter.format(instant) else timeFormatter.format(instant),
                doseType = shot.sourceName,
                doseCategory = category,
                amountMg = shot.mg,
                title = "${shot.mg}mg ${shot.sourceName}",
                description = if (shot.isPlanned) "Scheduled future intake" else "Logged intake",
                tags = if (shot.isPlanned) listOf("Planned") else emptyList(),
                isPlanned = shot.isPlanned,
                iconType = if (shot.mg <= 25) "bolt" else "coffee",
                // Older drinks are history: nothing left to act on
                curfewNote = if (includeDate) null else curfewNote(shot)
            )
        }

        val mappedTodayItems = todayShots.mapIndexed { index, shot ->
            mapDoseCard(shot, todayShots.size - index)
        }

        val todayTotalLoggedMg = todayShots.filter { !it.isPlanned }.sumOf { it.mg }
        val todayGroup = if (mappedTodayItems.isNotEmpty()) {
            DayDoseGroup(
                dateLabel = "Today, ${today.format(monthDayFormatter)}",
                doseCount = mappedTodayItems.size,
                totalMg = todayTotalLoggedMg,
                rangeStatus = if (todayTotalLoggedMg <= prefs.limitMg.toInt()) "Within Limit" else "Over Limit",
                items = mappedTodayItems
            )
        } else null

        val yesterdayShots = shots.filter { shot ->
            Instant.ofEpochMilli(shot.timestamp).atZone(zoneId).toLocalDate() == yesterday
        }
        val mappedYesterdayItems = yesterdayShots.mapIndexed { index, shot ->
            mapDoseCard(shot, yesterdayShots.size - index)
        }

        val earlierShots = shots.filter { shot ->
            Instant.ofEpochMilli(shot.timestamp).atZone(zoneId).toLocalDate() < yesterday
        }
        val mappedEarlierItems = earlierShots.mapIndexed { index, shot ->
            mapDoseCard(shot, earlierShots.size - index, includeDate = true)
        }

        val sevenDaysAgo = evalTime.minus(7, ChronoUnit.DAYS).toEpochMilli()
        val last7DaysLogged = shots.filter { !it.isPlanned && it.timestamp >= sevenDaysAgo }
        val hoursUntilSleep = snapshot.estimatedSleepReadyInstant?.let { readyInstant ->
            (Duration.between(evalTime, readyInstant).toMinutes().coerceAtLeast(0L)) / 60.0
        } ?: 0.0

        val advisory = advisoryAiService.generateTrendAdvisory(
            payload = SanitizedCaffeineTrendPayload(
                dailyConsumedMg = snapshot.dailyConsumedMg,
                configuredDailyLimitMg = prefs.limitMg,
                currentEstimatedRemainingMg = snapshot.estimatedRemainingMg,
                hoursUntilSleepThreshold = hoursUntilSleep,
                intakeCountLast7Days = last7DaysLogged.size,
                averageDailyMgLast7Days = last7DaysLogged.sumOf { it.mg } / 7.0
            ),
            isAiEnabled = prefs.aiEnabled,
            isCloudAiConsentGranted = prefs.cloudConsent
        )

        val yesterdaySummary = if (mappedYesterdayItems.isNotEmpty()) {
            "${mappedYesterdayItems.size} logs (${mappedYesterdayItems.sumOf { it.amountMg }} mg total)"
        } else "No doses recorded"

        ShotsUiState.Success(
            shots = shots,
            totalTelemetryDoses = shots.size,
            dailyConsumedMg = snapshot.dailyConsumedMg,
            dailyLimitMg = prefs.limitMg,
            microdoseQuantumMg = prefs.microdoseQuantumMg.toInt(),
            estimatedRemainingMg = snapshot.estimatedRemainingMg,
            timelineSeries = snapshot.timelineSeries,
            evaluatedAt = evalTime,
            sleepThresholdMg = prefs.sleepThresholdMg,
            weekTotals = dailyTotals(
                logs = shots.filter { !it.isPlanned }
                    .map { LogAmount(Instant.ofEpochMilli(it.timestamp), it.mg.toDouble()) },
                today = today,
                zoneId = zoneId
            ),
            todayGroup = todayGroup,
            yesterdayCount = mappedYesterdayItems.size,
            yesterdayTotalMg = mappedYesterdayItems.sumOf { it.amountMg },
            yesterdaySummaryText = yesterdaySummary,
            yesterdayItems = mappedYesterdayItems,
            earlierItems = mappedEarlierItems,
            advisoryResult = advisory
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShotsUiState.Loading
    )

    fun refreshEstimate() = estimateRefresh.update { it + 1 }

    fun onEvent(event: ShotsUiEvent) {
        when (event) {
            is ShotsUiEvent.DeleteShot -> {
                viewModelScope.launch {
                    repository.deleteShot(event.id)
                }
            }
            is ShotsUiEvent.LogShot -> {
                if (event.mg <= 0) return
                viewModelScope.launch {
                    val timestamp = Instant.now().plus(Duration.ofMinutes(event.offsetMinutes))
                    repository.addShot(
                        CaffeineShot(
                            id = UUID.randomUUID().toString(),
                            mg = event.mg,
                            timestamp = timestamp.toEpochMilli(),
                            sourceName = event.sourceName.ifBlank { "Quick Log" },
                            isPlanned = event.isPlanned
                        )
                    )
                    if (!event.isPlanned) {
                        nutritionRepository?.addCaffeineRecord(
                            amountMg = event.mg.toDouble(),
                            sourceName = event.sourceName.ifBlank { "Quick Log" },
                            timestamp = timestamp
                        )
                    }
                }
            }
        }
    }
}

internal fun curfewNoteText(leftMg: Double, thresholdMg: Double, drinkTime: Instant, zoneId: ZoneId): String {
    val isLate = drinkTime.atZone(zoneId).toLocalTime() >= EveningCurfew.START
    val whenText = if (isLate) "right after this drink" else "left at ${EveningCurfew.START_LABEL}"
    return "About ${leftMg.roundToInt()} mg $whenText, above your ${thresholdMg.roundToInt()} mg sleep threshold"
}
