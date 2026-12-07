package com.seacatz.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class IntelligenceSystemType(val displayName: String) {
    WIND("Wind Intelligence"),
    WAVE("Wave Intelligence"),
    TIDAL("Tidal Intelligence"),
    WATER("Water Intelligence"),
    MARINE("Marine Intelligence"),
    WEATHER("Weather Intelligence"),
    FORECAST("Forecast Intelligence"),
}

@Serializable
enum class SystemHealth(val label: String) {
    FRESH("Fresh"),
    PARTIAL("Partial"),
    STALE("Stale"),
    MISSING("Missing"),
    INVALID("Invalid"),
}

@Serializable
data class SystemAssessment(
    val system: IntelligenceSystemType,
    val health: SystemHealth,
    val summary: String,
    val provenance: DataProvenance?,
    val findings: List<String> = emptyList(),
    val caveats: List<String> = emptyList(),
    val missingMetrics: List<String> = emptyList(),
)

@Serializable
enum class TrendDirection(val label: String) {
    IMPROVING("Improving"),
    DETERIORATING("Deteriorating"),
    STABLE("Stable"),
    VARIABLE("Variable"),
    INSUFFICIENT_DATA("Insufficient data"),
}

@Serializable
data class PerSystemTrend(
    val system: IntelligenceSystemType,
    val description: String,
    val trend: TrendDirection,
)

@Serializable
data class ForecastIntelligenceResult(
    val horizon: ForecastHorizon,
    val generalTrend: TrendDirection,
    val summary: String,
    val confidenceNote: String,
    val perSystemTrends: List<PerSystemTrend>,
    val evaluatedPoints: Int,
    val issuedAtEpochMs: Long,
    val providerName: String,
    val caveats: List<String> = emptyList(),
)

@Serializable
enum class ActivityAssessmentState(val badgeLabel: String) {
    FAVORABLE("FAVORABLE"),
    MIXED("MIXED"),
    UNFAVORABLE("UNFAVORABLE"),
    INSUFFICIENT_DATA("INSUFFICIENT"),
    RULES_NOT_CONFIGURED("NO RULES"),
}

@Serializable
enum class ActivityOutlookState(val label: String) {
    IMPROVING("Improving"),
    DETERIORATING("Deteriorating"),
    STABLE("Stable"),
    VARIABLE("Variable"),
    INSUFFICIENT_DATA("Insufficient data"),
    RULES_NOT_CONFIGURED("No rules"),
}

@Serializable
enum class ContributionRating(val label: String) {
    PREFERRED("Preferred"),
    MANAGEABLE("Manageable"),
    CLEAR("Clear"),
    PARTIAL("Partial"),
    WATCH("Watch"),
    LIMITING("Limiting"),
    MISSING("Missing"),
    UNCONFIGURED("Unconfigured"),
}

@Serializable
data class SystemContribution(
    val system: IntelligenceSystemType,
    val detailLine: String,
    val ratingLabel: String,
    val rating: ContributionRating,
)

@Serializable
data class BrainReport(
    val locationId: String,
    val locationName: String,
    val activity: ActivityType,
    val generatedAtEpochMs: Long,
    val assessmentState: ActivityAssessmentState,
    val headline: String,
    val summary: String,
    val outlookState: ActivityOutlookState,
    val outlookSummary: String,
    val bestWindowLabel: String?,
    val freshSystemsCount: Int,
    val totalSystemsCount: Int = 7,
    val positiveDrivers: List<String>,
    val limitingAndMissingDrivers: List<String>,
    val systemAssessments: List<SystemAssessment>,
    val perSystemContributions: List<SystemContribution>,
    val forecastResult: ForecastIntelligenceResult,
    val activeWarnings: List<MarineWarning>,
    val warningFeedAvailable: Boolean,
    val safetyNotice: String,
    val ruleSetId: String,
    val ruleSetVersion: String,
    val brainVersion: String = "0.2.0",
    val provenanceSummary: String,
    val stepAssessments: Map<Long, ActivityAssessmentState> = emptyMap(),
)
