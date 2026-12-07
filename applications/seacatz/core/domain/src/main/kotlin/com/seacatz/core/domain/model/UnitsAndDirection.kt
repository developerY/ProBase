package com.seacatz.core.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class DirectionConvention(val label: String) {
    FROM("from"),
    TOWARD("toward"),
}

@Serializable
enum class UnitSystem(
    val displayName: String,
    val windUnitLabel: String,
    val waveUnitLabel: String,
    val tempUnitLabel: String,
    val distanceUnitLabel: String,
) {
    NAUTICAL_METRIC(
        displayName = "Nautical + Metric (kt, m, °C)",
        windUnitLabel = "kt",
        waveUnitLabel = "m",
        tempUnitLabel = "°C",
        distanceUnitLabel = "km",
    ),
    METRIC(
        displayName = "Metric (m/s, m, °C)",
        windUnitLabel = "m/s",
        waveUnitLabel = "m",
        tempUnitLabel = "°C",
        distanceUnitLabel = "km",
    ),
    IMPERIAL(
        displayName = "Imperial (mph, ft, °F)",
        windUnitLabel = "mph",
        waveUnitLabel = "ft",
        tempUnitLabel = "°F",
        distanceUnitLabel = "mi",
    ),
}

@Serializable
enum class ForecastHorizon(
    val label: String,
    val shortLabel: String,
    val hours: Int,
) {
    HOURS_24("24 hours", "24h", 24),
    DAYS_3("3 days", "3-day", 72),
    DAYS_7("7 days", "7-day", 168),
}

object UnitConverter {
    private const val MS_TO_KNOTS = 1.9438444924406
    private const val MS_TO_MPH = 2.2369362920544
    private const val METERS_TO_FEET = 3.2808398950131
    private const val KM_TO_MILES = 0.62137119223733

    fun msToKnots(ms: Double): Double = ms * MS_TO_KNOTS
    fun knotsToMs(knots: Double): Double = knots / MS_TO_KNOTS
    fun kmhToMs(kmh: Double): Double = kmh / 3.6

    fun convertSpeed(ms: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.NAUTICAL_METRIC -> ms * MS_TO_KNOTS
        UnitSystem.METRIC -> ms
        UnitSystem.IMPERIAL -> ms * MS_TO_MPH
    }

    fun formatSpeedValue(ms: Double, unitSystem: UnitSystem): String {
        val converted = convertSpeed(ms, unitSystem)
        return when (unitSystem) {
            UnitSystem.METRIC -> String.format(java.util.Locale.US, "%.1f", converted)
            else -> converted.roundToInt().toString()
        }
    }

    fun formatCurrentValue(ms: Double, unitSystem: UnitSystem): String {
        val converted = convertSpeed(ms, unitSystem)
        return String.format(java.util.Locale.US, "%.1f", converted)
    }

    fun convertHeight(meters: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.IMPERIAL -> meters * METERS_TO_FEET
        else -> meters
    }

    fun formatHeightValue(meters: Double, unitSystem: UnitSystem): String {
        val converted = convertHeight(meters, unitSystem)
        return String.format(java.util.Locale.US, "%.1f", converted)
    }

    fun convertTemperature(celsius: Double, unitSystem: UnitSystem): Double = when (unitSystem) {
        UnitSystem.IMPERIAL -> (celsius * 9.0 / 5.0) + 32.0
        else -> celsius
    }

    fun formatTempValue(celsius: Double, unitSystem: UnitSystem, decimals: Int = 0): String {
        val converted = convertTemperature(celsius, unitSystem)
        return if (decimals == 0) {
            converted.roundToInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.${decimals}f", converted)
        }
    }

    fun formatDistance(km: Double, unitSystem: UnitSystem): String {
        val value = if (unitSystem == UnitSystem.IMPERIAL) km * KM_TO_MILES else km
        return String.format(java.util.Locale.US, "%.1f %s", value, unitSystem.distanceUnitLabel)
    }

    fun normalizeDegrees(degrees: Double): Double {
        val mod = degrees % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }

    fun invertDirection(degrees: Double): Double = normalizeDegrees(degrees + 180.0)

    fun degreesToCompass(degrees: Double): String {
        val directions = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW",
        )
        val normalized = normalizeDegrees(degrees)
        val index = ((normalized + 11.25) / 22.5).toInt() % 16
        return directions[index]
    }

    fun formatCoordinates(lat: Double, lon: Double): String {
        val latSuffix = if (lat >= 0) "°N" else "°S"
        val lonSuffix = if (lon >= 0) "°E" else "°W"
        return String.format(
            java.util.Locale.US,
            "%.2f%s %.2f%s",
            abs(lat),
            latSuffix,
            abs(lon),
            lonSuffix,
        )
    }
}
