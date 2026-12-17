package com.seacatz.intelligence.forecast

import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.TidePhase
import com.seacatz.core.domain.model.TrendDirection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ForecastIntelligenceAnalyzerTest {

    private val analyzer = ForecastIntelligenceAnalyzer()
    private val now = 1_765_000_000_000L

    private fun point(hourOffset: Int, windMs: Double, waveM: Double = 1.0, tideM: Double = 1.2) = ForecastPoint(
        validAtEpochMs = now + hourOffset * 3_600_000L,
        windSpeedMs = windMs,
        windGustMs = windMs + 2.0,
        windDirectionFromDeg = 112.0,
        waveHeightMeters = waveM,
        wavePeriodSeconds = 7.0,
        waveDirectionFromDeg = 248.0,
        tideHeightMeters = tideM,
        tidePhase = TidePhase.RISING,
    )

    @Test
    fun `fewer than two points returns INSUFFICIENT_DATA`() {
        val result = analyzer.analyze(
            points = listOf(point(0, 8.0)),
            horizon = ForecastHorizon.HOURS_24,
            nowEpochMs = now,
            issuedAtEpochMs = now,
            providerName = "Open-Meteo",
        )
        assertEquals(TrendDirection.INSUFFICIENT_DATA, result.generalTrend)
    }

    @Test
    fun `mid-window wind reversal is classified as VARIABLE rather than STABLE`() {
        val trend = analyzer.evaluateSeriesTrend(
            values = listOf(6.0, 10.0, 6.0),
            tolerance = 1.5,
        )
        assertEquals(TrendDirection.VARIABLE, trend)
    }

    @Test
    fun `flat series within tolerance is classified as STABLE`() {
        val trend = analyzer.evaluateSeriesTrend(
            values = listOf(8.0, 8.4, 8.2, 8.1),
            tolerance = 1.5,
        )
        assertEquals(TrendDirection.STABLE, trend)
    }

    @Test
    fun `7-day horizon includes lower-confidence disclosure`() {
        val points = listOf(point(0, 9.5), point(24, 6.0), point(72, 8.5), point(120, 5.0))
        val result = analyzer.analyze(
            points = points,
            horizon = ForecastHorizon.DAYS_7,
            nowEpochMs = now,
            issuedAtEpochMs = now,
            providerName = "Open-Meteo",
            timezoneId = "Europe/Madrid",
        )
        assertTrue(result.confidenceNote.contains("Lower confidence"))
        assertTrue(result.caveats.any { it.contains("reduced accuracy") })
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

