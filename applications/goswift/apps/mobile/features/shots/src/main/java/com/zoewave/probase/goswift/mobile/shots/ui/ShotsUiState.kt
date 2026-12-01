package com.zoewave.probase.goswift.mobile.shots.ui

import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import com.zoewave.probase.goswift.model.CaffeineShot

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
    val accentColorHex: Long = 0xFFFF6F61,
    val iconType: String = "bolt"
)

data class DayDoseGroup(
    val dateLabel: String,
    val doseCount: Int,
    val totalMg: Int,
    val rangeStatus: String = "Optimal Range",
    val items: List<DoseCardItem>
)

sealed interface ShotsUiState {
    object Loading : ShotsUiState
    data class Success(
        val shots: List<CaffeineShot> = emptyList(),
        val totalTelemetryDoses: Int = 0,
        val dailyVelocityMg: Int = 0,
        val avgPulses: Double = 0.0,
        val fidelityPercent: Double = 0.0,
        val activeMicrodoseNumber: Int = 0,
        val estimatedRemainingMg: Double = 0.0,
        val todayGroup: DayDoseGroup? = null,
        val yesterdayCount: Int = 0,
        val yesterdayTotalMg: Int = 0,
        val yesterdaySummaryText: String = "",
        val yesterdayItems: List<DoseCardItem> = emptyList(),
        val monthlyTotalDoses: Int = 0,
        val monthlyTotalMassGrams: Double = 0.0,
        val monthlyCurfewScorePercent: Int = 0,
        val monthlyAvgIntervalHours: Double = 0.0,
        val advisoryResult: AdvisorySummaryResult? = null
    ) : ShotsUiState
}

sealed interface ShotsUiEvent {
    data class DeleteShot(val id: String) : ShotsUiEvent
    data class LogShot(val mg: Int) : ShotsUiEvent
}
