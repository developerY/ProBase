package com.seacatz.intelligence.forecast

import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.ForecastIntelligenceResult
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.PerSystemTrend
import com.seacatz.core.domain.model.TidePhase
import com.seacatz.core.domain.model.TrendDirection
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Analyzes multi-system forecast time series to describe how ocean and weather conditions change.
 * Critical rule: Without a sport context, Forecast Intelligence never claims conditions are universally "better" or "worse".
 */
class ForecastIntelligenceAnalyzer {
    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun analyze(
        points: List<ForecastPoint>,
        horizon: ForecastHorizon,
        nowEpochMs: Long,
        issuedAtEpochMs: Long,
        providerName: String,
        timezoneId: String = "UTC",
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): ForecastIntelligenceResult {
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("UTC"))
        val endMs = nowEpochMs + horizon.hours * 3_600_000L
        val windowPoints = points
            .filter { it.validAtEpochMs in (nowEpochMs - 3_600_000L)..endMs }
            .sortedBy { it.validAtEpochMs }

        val issuedTimeStr = Instant.ofEpochMilli(issuedAtEpochMs).atZone(zone).format(hourFormatter)
        val zoneShort = Instant.ofEpochMilli(nowEpochMs).atZone(zone).format(DateTimeFormatter.ofPattern("zzz"))

        val confidenceNote = when (horizon) {
            ForecastHorizon.HOURS_24 ->
                "24h hourly series · High short-range confidence ($providerName, issued $issuedTimeStr $zoneShort)."
            ForecastHorizon.DAYS_3 ->
                "3-day summary · Moderate confidence; verify wind & tide shifts closer to session ($providerName)."
            ForecastHorizon.DAYS_7 ->
                "7-day long-range outlook · Lower confidence (0.08° grid); verify closer to departure."
        }

        if (windowPoints.size < 2) {
            return ForecastIntelligenceResult(
                horizon = horizon,
                generalTrend = TrendDirection.INSUFFICIENT_DATA,
                summary = "Insufficient forecast points available for the ${horizon.label} window.",
                confidenceNote = confidenceNote,
                perSystemTrends = emptyList(),
                evaluatedPoints = windowPoints.size,
                issuedAtEpochMs = issuedAtEpochMs,
                providerName = providerName,
                caveats = listOf("Fewer than two time steps supplied in forecast window."),
            )
        }

        val perSystem = mutableListOf<PerSystemTrend>()

        // 1. Wind trend analysis (with reversal detection -> VARIABLE)
        val windSeries = windowPoints.mapNotNull { p -> p.windSpeedMs?.let { p to it } }
        val windTrend = evaluateSeriesTrend(
            values = windSeries.map { it.second },
            tolerance = 1.5, // ~3 kt
        )
        val windDesc = if (windSeries.size >= 2) {
            val startSpd = UnitConverter.formatSpeedValue(windSeries.first().second, unitSystem)
            val endSpd = UnitConverter.formatSpeedValue(windSeries.last().second, unitSystem)
            val unit = unitSystem.windUnitLabel
            val dirStr = windSeries.first().first.windDirectionFromDeg?.let {
                " ${UnitConverter.degreesToCompass(it)}"
            } ?: ""
            val changePoint = findSignificantShiftPoint(windSeries, 1.5)
            val shiftTime = changePoint?.let {
                " after ${Instant.ofEpochMilli(it.validAtEpochMs).atZone(zone).format(hourFormatter)} $zoneShort"
            } ?: ""
            when {
                windSeries.last().second < windSeries.first().second - 1.5 ->
                    "Wind easing from $startSpd $unit$dirStr to $endSpd $unit$shiftTime"
                windSeries.last().second > windSeries.first().second + 1.5 ->
                    "Wind strengthening from $startSpd $unit$dirStr to $endSpd $unit$shiftTime"
                windTrend == TrendDirection.VARIABLE ->
                    "Wind fluctuating between $startSpd and $endSpd $unit across ${horizon.shortLabel}"
                else ->
                    "Wind holding near $startSpd $unit$dirStr"
            }
        } else {
            "Insufficient wind forecast points"
        }
        perSystem.add(PerSystemTrend(IntelligenceSystemType.WIND, windDesc, windTrend))

        // 2. Wave trend analysis
        val waveSeries = windowPoints.mapNotNull { p -> p.waveHeightMeters?.let { p to it } }
        val waveTrend = evaluateSeriesTrend(
            values = waveSeries.map { it.second },
            tolerance = 0.25,
        )
        val waveDesc = if (waveSeries.size >= 2) {
            val startH = UnitConverter.formatHeightValue(waveSeries.first().second, unitSystem)
            val endH = UnitConverter.formatHeightValue(waveSeries.last().second, unitSystem)
            val unit = unitSystem.waveUnitLabel
            when {
                waveSeries.last().second < waveSeries.first().second - 0.25 ->
                    "Swell settling from $startH $unit to $endH $unit"
                waveSeries.last().second > waveSeries.first().second + 0.25 ->
                    "Swell building from $startH $unit to $endH $unit"
                waveTrend == TrendDirection.VARIABLE ->
                    "Wave height variable between $startH and $endH $unit"
                else ->
                    "Wave height steady near $startH $unit"
            }
        } else {
            "Insufficient wave forecast points"
        }
        perSystem.add(PerSystemTrend(IntelligenceSystemType.WAVE, waveDesc, waveTrend))

        // 3. Tide trend analysis
        val tideSeries = windowPoints.mapNotNull { p -> p.tideHeightMeters?.let { p to it } }
        val tidePeak = tideSeries.maxByOrNull { it.second }
        val tideTrend = evaluateSeriesTrend(
            values = tideSeries.map { it.second },
            tolerance = 0.25,
        )
        val tideDesc = if (tideSeries.size >= 2 && tidePeak != null) {
            val peakTime = Instant.ofEpochMilli(tidePeak.first.validAtEpochMs).atZone(zone).format(hourFormatter)
            val peakH = UnitConverter.formatHeightValue(tidePeak.second, unitSystem)
            val unit = unitSystem.waveUnitLabel
            if (tideSeries.first().first.tidePhase == TidePhase.RISING) {
                "tide rising to High ($peakH $unit LAT) at $peakTime $zoneShort"
            } else {
                "tide peaking at $peakH $unit LAT around $peakTime $zoneShort"
            }
        } else {
            "Tide series unavailable"
        }
        perSystem.add(PerSystemTrend(IntelligenceSystemType.TIDAL, tideDesc.replaceFirstChar { it.uppercase() }, tideTrend))

        // General non-sport-specific trend: if systems change direction or move in opposite directions, mark VARIABLE.
        val nonInsufficient = perSystem.map { it.trend }.filter { it != TrendDirection.INSUFFICIENT_DATA }
        val generalTrend = when {
            nonInsufficient.isEmpty() -> TrendDirection.INSUFFICIENT_DATA
            nonInsufficient.any { it == TrendDirection.VARIABLE } -> TrendDirection.VARIABLE
            nonInsufficient.distinct().size > 1 -> TrendDirection.VARIABLE
            else -> nonInsufficient.first()
        }

        val summary = "$windDesc; $tideDesc."
        val caveats = buildList {
            if (horizon == ForecastHorizon.DAYS_7) {
                add("Long-range 7-day forecast has reduced accuracy; treat as directional guidance only.")
            }
            add("Forecast Intelligence describes directional change; select a sport for suitability outlook.")
        }

        return ForecastIntelligenceResult(
            horizon = horizon,
            generalTrend = generalTrend,
            summary = summary,
            confidenceNote = confidenceNote,
            perSystemTrends = perSystem,
            evaluatedPoints = windowPoints.size,
            issuedAtEpochMs = issuedAtEpochMs,
            providerName = providerName,
            caveats = caveats,
        )
    }

    /**
     * Detects monotonic change vs mid-window sign reversal (VARIABLE) vs flat (STABLE).
     */
    internal fun evaluateSeriesTrend(values: List<Double>, tolerance: Double): TrendDirection {
        if (values.size < 2) return TrendDirection.INSUFFICIENT_DATA

        var hasIncrease = false
        var hasDecrease = false
        var anchor = values.first()

        for (i in 1 until values.size) {
            val delta = values[i] - anchor
            if (delta >= tolerance) {
                hasIncrease = true
                anchor = values[i]
            } else if (delta <= -tolerance) {
                hasDecrease = true
                anchor = values[i]
            }
        }

        val netDelta = values.last() - values.first()
        return when {
            hasIncrease && hasDecrease -> TrendDirection.VARIABLE
            abs(netDelta) < tolerance && !hasIncrease && !hasDecrease -> TrendDirection.STABLE
            else -> TrendDirection.VARIABLE // Non-sport general context: directional change is reported neutrally
        }
    }

    private fun findSignificantShiftPoint(
        series: List<Pair<ForecastPoint, Double>>,
        tolerance: Double,
    ): ForecastPoint? {
        if (series.size < 3) return null
        val start = series.first().second
        for (i in 1 until series.size) {
            if (abs(series[i].second - start) >= tolerance) {
                return series[i - 1].first
            }
        }
        return null
    }
}
