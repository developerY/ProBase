package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CaffeineAdvisoryAiServiceTest {

    private val service = DeterministicAdvisoryFallback()

    @Test
    fun `DisabledByUser when aiAdvisoryEnabled is false`() = runTest {
        val payload = SanitizedCaffeineTrendPayload(
            dailyConsumedMg = 0.0,
            configuredDailyLimitMg = 400.0,
            currentEstimatedRemainingMg = 0.0,
            hoursUntilSleepThreshold = 0.0,
            intakeCountLast7Days = 0,
            averageDailyMgLast7Days = 0.0
        )
        val result = service.generateTrendAdvisory(payload, isAiEnabled = false, isCloudAiConsentGranted = false)
        assertThat(result).isEqualTo(AdvisorySummaryResult.DisabledByUser)
    }

    @Test
    fun `within daily limit produces deterministic local summary with 7-day trend`() = runTest {
        val payload = SanitizedCaffeineTrendPayload(
            dailyConsumedMg = 160.0,
            configuredDailyLimitMg = 400.0,
            currentEstimatedRemainingMg = 72.4,
            hoursUntilSleepThreshold = 2.8,
            intakeCountLast7Days = 14,
            averageDailyMgLast7Days = 185.0
        )

        val result = service.generateTrendAdvisory(payload, isAiEnabled = true, isCloudAiConsentGranted = false)
        assertThat(result).isInstanceOf(AdvisorySummaryResult.FallbackDeterministic::class.java)
        val fallback = result as AdvisorySummaryResult.FallbackDeterministic
        assertThat(fallback.summaryText).contains("160 mg")
        assertThat(fallback.summaryText).contains("within your 400 mg daily limit")
        assertThat(fallback.summaryText).contains("185 mg/day")
    }

    @Test
    fun `exceeding daily limit flags above-limit status with sleep threshold projection`() = runTest {
        val payload = SanitizedCaffeineTrendPayload(
            dailyConsumedMg = 440.0,
            configuredDailyLimitMg = 400.0,
            currentEstimatedRemainingMg = 210.0,
            hoursUntilSleepThreshold = 10.4,
            intakeCountLast7Days = 18,
            averageDailyMgLast7Days = 310.0
        )

        val result = service.generateTrendAdvisory(payload, isAiEnabled = true, isCloudAiConsentGranted = false)
        assertThat(result).isInstanceOf(AdvisorySummaryResult.FallbackDeterministic::class.java)
        val fallback = result as AdvisorySummaryResult.FallbackDeterministic
        assertThat(fallback.summaryText).contains("above your 400 mg daily limit")
        assertThat(fallback.summaryText).contains("10.4h")
    }

    @Test
    fun `Privacy Wall check - SanitizedCaffeineTrendPayload excludes Health Connect and Calculator Profile fields`() {
        val props = SanitizedCaffeineTrendPayload::class.java.declaredFields
        props.forEach { prop ->
            val typeName = prop.type.name.lowercase()
            assertThat(typeName).doesNotContain("health")
            assertThat(typeName).doesNotContain("profile")

            val name = prop.name.lowercase()
            if (prop.name != "hoursUntilSleepThreshold") {
                assertThat(name).doesNotContain("hrv")
                assertThat(name).doesNotContain("sleep")
                assertThat(name).doesNotContain("steps")
                assertThat(name).doesNotContain("heartrate")
            }
            assertThat(name).doesNotContain("ageyears")
            assertThat(name).doesNotContain("weight")
            assertThat(name).doesNotContain("height")
        }
    }
}
