package com.seacatz.intelligence.wave

import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.model.WaveReading
import kotlin.math.roundToInt

class WaveIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 180L,
) {
    fun analyze(
        reading: WaveReading?,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.WAVE,
                health = SystemHealth.MISSING,
                summary = "No wave or swell reading supplied.",
                provenance = null,
                missingMetrics = listOf("Significant wave height", "Wave period", "Wave direction"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val hs = reading.significantHeightMeters
        val period = reading.dominantPeriodSeconds
        val dir = reading.meanDirectionDegreesFrom

        if (hs == null) {
            missing.add("Significant wave height")
        } else if (hs < 0.0 || hs > 35.0 || hs.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.WAVE,
                health = SystemHealth.INVALID,
                summary = "Invalid wave height value rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
                caveats = listOf("Wave height out of physical bounds: $hs m"),
            )
        }

        if (period == null) {
            missing.add("Dominant wave period")
        } else if (period <= 0.0 || period > 35.0 || period.isNaN()) {
            caveats.add("Invalid wave period discarded.")
        }

        if (dir == null) {
            missing.add("Wave direction")
        }

        if (reading.primarySwell == null) {
            missing.add("Primary swell component")
        } else {
            val s = reading.primarySwell!!
            findings.add(
                "Primary swell ${UnitConverter.formatHeightValue(s.heightMeters, unitSystem)} ${unitSystem.waveUnitLabel} " +
                    "@ ${s.periodSeconds.roundToInt()} s from ${UnitConverter.degreesToCompass(s.directionDegreesFrom)}"
            )
        }

        if (reading.windWave != null) {
            val ww = reading.windWave!!
            findings.add(
                "Wind wave ${UnitConverter.formatHeightValue(ww.heightMeters, unitSystem)} ${unitSystem.waveUnitLabel} " +
                    "@ ${ww.periodSeconds.roundToInt()} s from ${UnitConverter.degreesToCompass(ww.directionDegreesFrom)}"
            )
        }

        if (reading.isOffshoreGridModel) {
            caveats.add("Offshore grid wave height is not equivalent to breaking wave height at the shore.")
        }

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE || ageMinutes > staleThresholdMinutes
        if (isStale) {
            caveats.add("Wave data is stale (${ageMinutes}m old).")
        }

        val hsText = hs?.let { "${UnitConverter.formatHeightValue(it, unitSystem)} ${unitSystem.waveUnitLabel}" } ?: "Not available"
        val periodText = period?.takeIf { it > 0 && it <= 35 }?.let { " @ ${it.roundToInt()} s" } ?: ""
        val dirText = dir?.let { " ${UnitConverter.degreesToCompass(it)}" } ?: ""

        if (hs != null) {
            findings.add(0, "Significant wave $hsText$periodText$dirText (from).")
        }

        val health = when {
            hs == null -> SystemHealth.MISSING
            isStale -> SystemHealth.STALE
            period == null || dir == null -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        return SystemAssessment(
            system = IntelligenceSystemType.WAVE,
            health = health,
            summary = "$hsText$periodText$dirText (${reading.provenance.dataKind.badgeLabel})",
            provenance = reading.provenance.copy(
                qualityStatus = if (isStale) QualityStatus.STALE else reading.provenance.qualityStatus,
            ),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
