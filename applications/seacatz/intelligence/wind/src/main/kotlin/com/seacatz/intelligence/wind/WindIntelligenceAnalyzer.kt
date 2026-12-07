package com.seacatz.intelligence.wind

import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.model.WindReading

class WindIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 90L,
    private val futureSkewToleranceMinutes: Long = 15L,
) {
    fun analyze(
        reading: WindReading?,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.WIND,
                health = SystemHealth.MISSING,
                summary = "No wind reading supplied.",
                provenance = null,
                missingMetrics = listOf("Sustained wind", "Wind gusts", "Wind direction"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val sustained = reading.sustainedSpeedMs
        val gust = reading.gustSpeedMs
        val rawDir = reading.directionDegrees

        // Validate future-dated clock skew for observations
        val isFutureObservation = reading.provenance.dataKind == DataKind.OBSERVATION &&
            (reading.provenance.validAtEpochMs - nowEpochMs) > futureSkewToleranceMinutes * 60_000L

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE ||
            (reading.provenance.dataKind == DataKind.OBSERVATION && ageMinutes > staleThresholdMinutes)

        if (sustained == null) {
            missing.add("Sustained wind speed")
        } else if (sustained < 0.0 || sustained > 120.0 || sustained.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.WIND,
                health = SystemHealth.INVALID,
                summary = "Invalid wind speed value rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
                caveats = listOf("Sustained speed out of physical bounds: $sustained m/s"),
            )
        }

        if (gust == null) {
            missing.add("Wind gust speed")
        } else if (gust < 0.0 || gust > 150.0 || gust.isNaN()) {
            caveats.add("Invalid wind gust value discarded.")
        } else if (sustained != null && gust < sustained) {
            caveats.add("Reported gust is lower than sustained wind; gust spread withheld.")
        }

        val normalizedFromDeg: Double? = rawDir?.let { deg ->
            when (reading.directionConvention) {
                DirectionConvention.FROM -> UnitConverter.normalizeDegrees(deg)
                DirectionConvention.TOWARD -> UnitConverter.invertDirection(deg)
            }
        }
        if (normalizedFromDeg == null) {
            missing.add("Wind direction")
        } else if (reading.directionConvention == DirectionConvention.TOWARD) {
            caveats.add("Direction converted from TOWARD to meteorological FROM convention.")
        }

        if (reading.provenance.dataKind == DataKind.MODEL_ESTIMATE) {
            caveats.add("Modeled ${reading.measurementHeightMeters.toInt()} m grid wind; local topography may alter spot wind.")
        }
        if (isFutureObservation) {
            caveats.add("Observation timestamp is ahead of local clock.")
        }
        if (isStale) {
            caveats.add("Wind reading is stale (${ageMinutes}m old).")
        }

        val speedText = sustained?.let {
            "${UnitConverter.formatSpeedValue(it, unitSystem)} ${unitSystem.windUnitLabel}"
        } ?: "Not available"

        val dirText = normalizedFromDeg?.let {
            "${UnitConverter.degreesToCompass(it)} (${it.toInt()}° from)"
        } ?: "Dir unknown"

        val gustText = if (gust != null && sustained != null && gust >= sustained) {
            val spreadKt = UnitConverter.msToKnots(gust - sustained)
            val variability = when {
                spreadKt <= 4.0 -> "steady"
                spreadKt <= 8.0 -> "moderate gusts"
                else -> "gusty"
            }
            findings.add("Gust ${UnitConverter.formatSpeedValue(gust, unitSystem)} ${unitSystem.windUnitLabel} ($variability)")
            " · Gust ${UnitConverter.formatSpeedValue(gust, unitSystem)} ${unitSystem.windUnitLabel}"
        } else {
            ""
        }

        if (sustained != null) {
            findings.add("Sustained $speedText $dirText at ${reading.measurementHeightMeters.toInt()} m height.")
        }

        val effectiveQuality = when {
            isFutureObservation -> QualityStatus.FUTURE_DATED
            isStale -> QualityStatus.STALE
            sustained == null -> QualityStatus.MISSING
            else -> reading.provenance.qualityStatus
        }

        val health = when {
            sustained == null -> SystemHealth.MISSING
            isFutureObservation -> SystemHealth.INVALID
            isStale -> SystemHealth.STALE
            missing.isNotEmpty() -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        return SystemAssessment(
            system = IntelligenceSystemType.WIND,
            health = health,
            summary = "$speedText $dirText$gustText (${reading.provenance.dataKind.badgeLabel})",
            provenance = reading.provenance.copy(qualityStatus = effectiveQuality),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
