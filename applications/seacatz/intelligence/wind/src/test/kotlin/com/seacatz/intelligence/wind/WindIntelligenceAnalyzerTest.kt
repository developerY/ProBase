package com.seacatz.intelligence.wind

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.WindReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WindIntelligenceAnalyzerTest {

    private val analyzer = WindIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L

    private fun provenance(
        validAt: Long = now - 5 * 60_000L,
        kind: DataKind = DataKind.OBSERVATION,
    ) = DataProvenance(
        providerName = "TestStation",
        modelOrStation = "Tarifa Buoy",
        dataKind = kind,
        issuedAtEpochMs = validAt,
        validAtEpochMs = validAt,
        retrievedAtEpochMs = now,
    )

    @Test
    fun `valid observation returns FRESH with compass direction and gust finding`() {
        val reading = WindReading(
            sustainedSpeedMs = 9.26, // 18 kt
            gustSpeedMs = 11.83,     // 23 kt
            directionDegrees = 112.0, // ESE
            directionConvention = DirectionConvention.FROM,
            provenance = provenance(),
        )
        val result = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.FRESH, result.health)
        assertTrue(result.summary.contains("18 kt"))
        assertTrue(result.summary.contains("ESE"))
        assertTrue(result.findings.any { it.contains("Gust 23 kt") })
    }

    @Test
    fun `missing reading returns MISSING with explicit missing metrics`() {
        val result = analyzer.analyze(null, now)
        assertEquals(SystemHealth.MISSING, result.health)
        assertTrue(result.missingMetrics.isNotEmpty())
    }

    @Test
    fun `stale observation is marked STALE`() {
        val reading = WindReading(
            sustainedSpeedMs = 8.0,
            gustSpeedMs = 10.0,
            directionDegrees = 90.0,
            provenance = provenance(validAt = now - 180 * 60_000L),
        )
        val result = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.STALE, result.health)
        assertEquals(QualityStatus.STALE, result.provenance?.qualityStatus)
    }

    @Test
    fun `negative or out-of-bounds wind speed is rejected as INVALID`() {
        val reading = WindReading(
            sustainedSpeedMs = -4.0,
            gustSpeedMs = 10.0,
            directionDegrees = 90.0,
            provenance = provenance(),
        )
        val result = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.INVALID, result.health)
    }

    @Test
    fun `future-dated observation is marked FUTURE_DATED and INVALID`() {
        val reading = WindReading(
            sustainedSpeedMs = 8.0,
            gustSpeedMs = 10.0,
            directionDegrees = 90.0,
            provenance = provenance(validAt = now + 60 * 60_000L, kind = DataKind.OBSERVATION),
        )
        val result = analyzer.analyze(reading, now)
        assertEquals(SystemHealth.INVALID, result.health)
        assertEquals(QualityStatus.FUTURE_DATED, result.provenance?.qualityStatus)
    }

    @Test
    fun `TOWARD direction convention is normalized to meteorological FROM`() {
        val reading = WindReading(
            sustainedSpeedMs = 10.0,
            gustSpeedMs = 12.0,
            directionDegrees = 270.0, // blowing toward West -> from East (90 deg)
            directionConvention = DirectionConvention.TOWARD,
            provenance = provenance(),
        )
        val result = analyzer.analyze(reading, now)
        assertTrue(result.summary.contains("E (90° from)"))
        assertTrue(result.caveats.any { it.contains("TOWARD") })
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

