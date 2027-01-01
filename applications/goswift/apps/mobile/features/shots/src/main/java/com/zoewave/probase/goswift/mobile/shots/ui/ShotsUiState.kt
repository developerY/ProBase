package com.zoewave.probase.goswift.mobile.shots.ui

import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import com.zoewave.probase.goswift.data.caffeine.TelemetryPoint
import com.zoewave.probase.goswift.data.stats.DayTotal
import com.zoewave.probase.goswift.model.CaffeineShot
import java.time.Instant

data class DoseCardItem(
    val id: String,
    val doseNumber: Int,
    val time: String,
    val doseType: String,
    val doseCategory: String,
    val amountMg: Int,
    val title: String,
    val description: String,
    val tags: List<String>,
    val isPlanned: Boolean = false,
    val iconType: String = "bolt",
    /** Set when the Evening Curfew setting is on and this drink breaks it. */
    val curfewNote: String? = null
)

data class DayDoseGroup(
    val dateLabel: String,
    val doseCount: Int,
    val totalMg: Int,
    val rangeStatus: String = "Within Limit",
    val items: List<DoseCardItem>
)

sealed interface ShotsUiState {
    object Loading : ShotsUiState
    data class Success(
        val shots: List<CaffeineShot> = emptyList(),
        val totalTelemetryDoses: Int = 0,
        val dailyConsumedMg: Double = 0.0,
        val dailyLimitMg: Double = 400.0,
        val microdoseQuantumMg: Int = 15,
        val estimatedRemainingMg: Double = 0.0,
        val timelineSeries: List<TelemetryPoint> = emptyList(),
        val evaluatedAt: Instant = Instant.EPOCH,
        val sleepThresholdMg: Double = 50.0,
        val weekTotals: List<DayTotal> = emptyList(),
        val todayGroup: DayDoseGroup? = null,
        val yesterdayCount: Int = 0,
        val yesterdayTotalMg: Int = 0,
        val yesterdaySummaryText: String = "",
        val yesterdayItems: List<DoseCardItem> = emptyList(),
        val earlierItems: List<DoseCardItem> = emptyList(),
        val advisoryResult: AdvisorySummaryResult? = null
    ) : ShotsUiState
}

sealed interface ShotsUiEvent {
    data class DeleteShot(val id: String) : ShotsUiEvent
    data class LogShot(
        val mg: Int,
        val sourceName: String = "Quick Log",
        val isPlanned: Boolean = false,
        val offsetMinutes: Long = 0L
    ) : ShotsUiEvent
}
