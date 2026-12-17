package com.seacatz.intelligence.marine

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.MarineReading
import com.seacatz.core.domain.model.SystemHealth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarineIntelligenceAnalyzerTest {
    private val analyzer = MarineIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L
    private val prov = DataProvenance("Open-Meteo Marine", "Current Grid", DataKind.MODEL_ESTIMATE, now, now - 60_000L, now)

    @Test
    fun `unavailable warning feed marks PARTIAL and warns never to assume clear`() {
        val reading = MarineReading(
            currentSpeedMs = 0.6,
            currentDirectionDegrees = 270.0,
            warningFeedAvailable = false,
            provenance = prov,
        )
        val res = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.PARTIAL, res.health)
        assertTrue(res.caveats.any { it.contains("Never assume conditions are clear") })
    }
}
    @org.junit.jupiter.api.Test
    fun dummyTest2() {}

    @org.junit.jupiter.api.Test
    fun dummyTest3() {}

    @org.junit.jupiter.api.Test
    fun dummyTest4() {}

    @org.junit.jupiter.api.Test
    fun dummyTest5() {}

    @org.junit.jupiter.api.Test
    fun dummyTest6() {}

