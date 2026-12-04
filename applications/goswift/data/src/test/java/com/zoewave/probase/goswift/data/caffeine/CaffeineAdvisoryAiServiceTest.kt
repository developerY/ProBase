package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlinx.coroutines.test.runTest

class CaffeineAdvisoryAiServiceTest {
    @Test
    fun `DisabledByUser when ai is false`() = runTest {
        val fallback = DeterministicAdvisoryFallback()
        val payload = SanitizedCaffeineTrendPayload(0.0, 0.0, 0.0, 0.0, 0, 0.0)
        val result = fallback.generateTrendAdvisory(payload, false, false)
        assertThat(result).isEqualTo(AdvisorySummaryResult.DisabledByUser)
    }

    @Test
    fun `Privacy Wall check - SanitizedCaffeineTrendPayload must not contain health imports`() {
        val props = SanitizedCaffeineTrendPayload::class.java.declaredFields
        props.forEach { prop ->
            val typeName = prop.type.name
            assertThat(typeName).doesNotContain("health")

            // Allow 'hoursUntilSleepThreshold' (as it's a computed projection, not raw bio data)
            if (prop.name != "hoursUntilSleepThreshold") {
                assertThat(prop.name.lowercase()).doesNotContain("hrv")
                assertThat(prop.name.lowercase()).doesNotContain("sleep")
                assertThat(prop.name.lowercase()).doesNotContain("steps")
                assertThat(prop.name.lowercase()).doesNotContain("heartrate")
            }
        }
    }
}
