package com.zoewave.probase.goswift.data.caffeine

data class SanitizedCaffeineTrendPayload(
    val dailyConsumedMg: Double,
    val configuredDailyLimitMg: Double,
    val currentEstimatedRemainingMg: Double,
    val hoursUntilSleepThreshold: Double,
    val intakeCountLast7Days: Int,
    val averageDailyMgLast7Days: Double
)

sealed interface AdvisorySummaryResult {
    data class Available(val summaryText: String, val isOnDevice: Boolean) : AdvisorySummaryResult
    data class FallbackDeterministic(val summaryText: String, val reason: String) : AdvisorySummaryResult
    data object DisabledByUser : AdvisorySummaryResult
}

interface CaffeineAdvisoryAiService {
    suspend fun generateTrendAdvisory(
        payload: SanitizedCaffeineTrendPayload,
        isAiEnabled: Boolean,
        isCloudAiConsentGranted: Boolean
    ): AdvisorySummaryResult
}

class DeterministicAdvisoryFallback : CaffeineAdvisoryAiService {
    override suspend fun generateTrendAdvisory(
        payload: SanitizedCaffeineTrendPayload,
        isAiEnabled: Boolean,
        isCloudAiConsentGranted: Boolean
    ): AdvisorySummaryResult {
        if (!isAiEnabled) return AdvisorySummaryResult.DisabledByUser

        val summary = buildString {
            append("Today: ${payload.dailyConsumedMg.toInt()} mg logged ")
            if (payload.dailyConsumedMg > payload.configuredDailyLimitMg) {
                append("(above your ${payload.configuredDailyLimitMg.toInt()} mg daily limit). ")
            } else {
                append("(within your ${payload.configuredDailyLimitMg.toInt()} mg daily limit). ")
            }
            if (payload.hoursUntilSleepThreshold > 0.0) {
                append(
                    "Estimated clearance to sleep threshold in ~${
                        String.format(java.util.Locale.US, "%.1f", payload.hoursUntilSleepThreshold)
                    }h."
                )
            } else {
                append("Currently at or below your sleep threshold.")
            }
            if (payload.intakeCountLast7Days > 0) {
                append(" 7-day average: ${payload.averageDailyMgLast7Days.toInt()} mg/day (${payload.intakeCountLast7Days} logs).")
            }
        }

        return AdvisorySummaryResult.FallbackDeterministic(
            summaryText = summary,
            reason = "On-device deterministic trend summary"
        )
    }
}
