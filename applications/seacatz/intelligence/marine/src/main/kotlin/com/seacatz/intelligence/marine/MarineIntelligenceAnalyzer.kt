package com.seacatz.intelligence.marine

import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.MarineReading
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem

class MarineIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 180L,
) {
    fun analyze(
        reading: MarineReading?,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.MARINE,
                health = SystemHealth.MISSING,
                summary = "No marine current or advisory feed supplied.",
                provenance = null,
                caveats = listOf("No warning feed supplied. Absence of warning data is not an all-clear."),
                missingMetrics = listOf("Ocean current", "Official marine warnings"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val currentSpeed = reading.currentSpeedMs
        val currentDir = reading.currentDirectionDegrees

        if (currentSpeed == null) {
            missing.add("Marine current speed")
        } else if (currentSpeed < 0.0 || currentSpeed > 10.0 || currentSpeed.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.MARINE,
                health = SystemHealth.INVALID,
                summary = "Invalid marine current speed rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
            )
        }

        val towardDeg = currentDir?.let { deg ->
            when (reading.currentDirectionConvention) {
                DirectionConvention.TOWARD -> UnitConverter.normalizeDegrees(deg)
                DirectionConvention.FROM -> UnitConverter.invertDirection(deg)
            }
        }
        if (towardDeg == null) {
            missing.add("Marine current direction")
        }

        if (reading.isModeledCurrent) {
            caveats.add("Modeled ocean current (${reading.provenance.spatialResolution ?: "coarse grid"}); not a measured nearshore current or navigation chart.")
        }

        val activeWarnings = reading.warnings.filter { it.validUntilEpochMs >= nowEpochMs }
        if (!reading.warningFeedAvailable) {
            missing.add("Official warning feed")
            caveats.add("Official warning feed could not be retrieved. Never assume conditions are clear.")
        } else if (activeWarnings.isEmpty()) {
            findings.add("No active warnings retrieved from ${reading.warningFeedIssuer ?: "configured feed"}.")
        } else {
            activeWarnings.forEach { warning ->
                findings.add("${warning.issuer} [${warning.severity.badgeLabel}]: ${warning.title} (${warning.affectedArea})")
            }
        }

        val currentText = currentSpeed?.let { speed ->
            val formatted = "${UnitConverter.formatCurrentValue(speed, unitSystem)} ${unitSystem.windUnitLabel}"
            val dirStr = towardDeg?.let { " ${UnitConverter.degreesToCompass(it)} (toward)" } ?: ""
            findings.add(0, "Current $formatted$dirStr.")
            "$formatted${towardDeg?.let { " ${UnitConverter.degreesToCompass(it)} current" } ?: " current"}"
        } ?: "Current unavailable"

        val advisoryText = when {
            !reading.warningFeedAvailable -> " · Warning feed unavailable"
            activeWarnings.size == 1 -> " · 1 advisory"
            activeWarnings.size > 1 -> " · ${activeWarnings.size} advisories"
            else -> " · 0 retrieved"
        }

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE || ageMinutes > staleThresholdMinutes

        val health = when {
            currentSpeed == null && !reading.warningFeedAvailable -> SystemHealth.MISSING
            isStale -> SystemHealth.STALE
            missing.isNotEmpty() -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        return SystemAssessment(
            system = IntelligenceSystemType.MARINE,
            health = health,
            summary = "$currentText$advisoryText",
            provenance = reading.provenance.copy(
                qualityStatus = if (isStale) QualityStatus.STALE else reading.provenance.qualityStatus,
            ),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
