package com.zoewave.probase.goswift.mobile.shots.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import com.zoewave.probase.goswift.data.caffeine.CaffeineAdvisoryAiService
import com.zoewave.probase.goswift.data.caffeine.SanitizedCaffeineTrendPayload
import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ShotsViewModel @Inject constructor(
    private val repository: ShotRepository,
    private val advisoryAiService: CaffeineAdvisoryAiService
) : ViewModel() {

    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a").withZone(ZoneId.systemDefault())
    private val monthDayFormatter = DateTimeFormatter.ofPattern("MMM dd")

    private val advisoryResultFlow = MutableStateFlow<AdvisorySummaryResult?>(null)

    val uiState: StateFlow<ShotsUiState> = combine(
        repository.getAllShots(),
        advisoryResultFlow
    ) { shots, advisoryResult ->
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val todayShots = shots.filter { shot ->
            Instant.ofEpochMilli(shot.timestamp).atZone(zoneId).toLocalDate() == today
        }

        val mappedItems = todayShots.mapIndexed { index, shot ->
            val doseNum = todayShots.size - index
            DoseCardItem(
                id = shot.id,
                doseNumber = doseNum,
                time = timeFormatter.format(Instant.ofEpochMilli(shot.timestamp)),
                doseType = shot.sourceName,
                doseCategory = if (shot.mg <= 25) "MICRO-DROP" else "BOLUS DOSE",
                amountMg = shot.mg,
                title = "${shot.mg}mg Fuel Ingestion",
                description = shot.sourceName,
                tags = listOf(),
                accentColorHex = if (shot.mg <= 25) 0xFFFF6F61 else 0xFFFDBA74,
                iconType = if (shot.mg <= 25) "bolt" else "coffee"
            )
        }

        val dateLabel = "Today, ${today.format(monthDayFormatter)}"
        
        val todayGroup = if (mappedItems.isNotEmpty()) {
            DayDoseGroup(
                dateLabel = dateLabel,
                doseCount = mappedItems.size,
                totalMg = mappedItems.sumOf { it.amountMg },
                rangeStatus = "Optimal Range",
                items = mappedItems
            )
        } else null

        val yesterday = today.minusDays(1)
        val yesterdayShots = shots.filter { shot ->
            Instant.ofEpochMilli(shot.timestamp).atZone(zoneId).toLocalDate() == yesterday
        }

        val mappedYesterdayItems = yesterdayShots.mapIndexed { index, shot ->
            val doseNum = yesterdayShots.size - index
            DoseCardItem(
                id = shot.id,
                doseNumber = doseNum,
                time = timeFormatter.format(Instant.ofEpochMilli(shot.timestamp)),
                doseType = shot.sourceName,
                doseCategory = if (shot.mg <= 25) "MICRO-DROP" else "BOLUS DOSE",
                amountMg = shot.mg,
                title = "${shot.mg}mg Fuel Ingestion",
                description = shot.sourceName,
                tags = listOf(),
                accentColorHex = if (shot.mg <= 25) 0xFFFF6F61 else 0xFFFDBA74,
                iconType = if (shot.mg <= 25) "bolt" else "coffee"
            )
        }

        val totalDoses = shots.size

        val yesterdaySummary = if (mappedYesterdayItems.isNotEmpty()) {
            "#${mappedYesterdayItems.first().doseNumber} - #${mappedYesterdayItems.last().doseNumber} (${mappedYesterdayItems.joinToString(", ") { "${it.amountMg}mg" }})"
        } else "No doses recorded"

        ShotsUiState.Success(
            shots = shots,
            totalTelemetryDoses = totalDoses,
            todayGroup = todayGroup,
            yesterdayCount = mappedYesterdayItems.size,
            yesterdayTotalMg = mappedYesterdayItems.sumOf { it.amountMg },
            yesterdaySummaryText = yesterdaySummary,
            yesterdayItems = mappedYesterdayItems,
            advisoryResult = advisoryResult
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShotsUiState.Loading
    )

    init {
        viewModelScope.launch {
            val result = advisoryAiService.generateTrendAdvisory(
                SanitizedCaffeineTrendPayload(
                    dailyConsumedMg = 0.0, 
                    configuredDailyLimitMg = 400.0, 
                    currentEstimatedRemainingMg = 0.0, 
                    hoursUntilSleepThreshold = 5.0, 
                    intakeCountLast7Days = 0, 
                    averageDailyMgLast7Days = 0.0
                ),
                isAiEnabled = false,
                isCloudAiConsentGranted = false
            )
            advisoryResultFlow.value = result
        }
    }

    fun onEvent(event: ShotsUiEvent) {
        when (event) {
            is ShotsUiEvent.DeleteShot -> {
                viewModelScope.launch {
                    repository.deleteShot(event.id)
                }
            }
            is ShotsUiEvent.LogShot -> {
                viewModelScope.launch {
                    repository.addShot(
                        CaffeineShot(
                            id = UUID.randomUUID().toString(),
                            mg = event.mg,
                            timestamp = System.currentTimeMillis(),
                            sourceName = "Quick Log",
                            isPlanned = false
                        )
                    )
                }
            }
        }
    }
}
