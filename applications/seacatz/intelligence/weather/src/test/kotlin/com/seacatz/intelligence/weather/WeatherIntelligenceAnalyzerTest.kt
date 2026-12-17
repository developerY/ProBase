package com.seacatz.intelligence.weather

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.WeatherReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WeatherIntelligenceAnalyzerTest {
    private val analyzer = WeatherIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L
    private val prov = DataProvenance("AEMET", "Tarifa Station", DataKind.OBSERVATION, now, now - 60_000L, now)

    @Test
    fun `valid weather reading distinguishes forecast precipitation probability from official warnings`() {
        val reading = WeatherReading(
            airTempC = 19.0,
            uvIndex = 4.0,
            precipitationProbabilityPercent = 20,
            skyCondition = "Clear sky",
            stormRiskFlag = true,
            provenance = prov,
        )
        val res = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.FRESH, res.health)
        assertTrue(res.findings.any { it.contains("not an official weather warning") })
        assertTrue(res.caveats.any { it.contains("storm indicator") })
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

