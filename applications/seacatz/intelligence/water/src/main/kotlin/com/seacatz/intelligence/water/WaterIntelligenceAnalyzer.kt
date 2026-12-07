package com.seacatz.intelligence.water

import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.model.WaterQualityStatus
import com.seacatz.core.domain.model.WaterReading

class WaterIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 360L,
) {
    fun analyze(
        reading: WaterReading?,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.WATER,
                health = SystemHealth.MISSING,
                summary = "No water temperature or quality reading supplied.",
                provenance = null,
                missingMetrics = listOf("Sea surface temperature", "Water quality"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val sst = reading.seaSurfaceTempC
        if (sst == null) {
            missing.add("Sea surface temperature")
        } else if (sst < -3.0 || sst > 45.0 || sst.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.WATER,
                health = SystemHealth.INVALID,
                summary = "Invalid sea surface temperature rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
            )
        } else {
            val tempStr = "${UnitConverter.formatTempValue(sst, unitSystem, decimals = 1)} ${unitSystem.tempUnitLabel}"
            findings.add("$tempStr (${reading.tempDepthNote}).")
            caveats.add("Sea-surface temperature may differ from immersion depth temperature near shore.")
        }

        // Strict rule: never label water quality "good" without an authoritative source & sample date
        val hasAuthoritativeQuality = reading.waterQualityStatus != WaterQualityStatus.NO_READING &&
            !reading.waterQualityAuthority.isNullOrBlank() &&
            !reading.waterQualitySampleDate.isNullOrBlank()

        val qualitySummary = if (hasAuthoritativeQuality) {
            findings.add(
                "Water quality: ${reading.waterQualityStatus.label} " +
                    "(${reading.waterQualityAuthority}, sampled ${reading.waterQualitySampleDate})."
            )
            reading.waterQualityStatus.label
        } else {
            missing.add("Water quality")
            caveats.add("No recent authoritative water-quality sample retrieved. Absence of an advisory is not confirmation of water quality.")
            "Quality missing"
        }

        if (reading.visibilityMeters != null && !reading.visibilitySource.isNullOrBlank()) {
            findings.add("Water visibility: ${reading.visibilityMeters} m (${reading.visibilitySource}).")
        }

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE || ageMinutes > staleThresholdMinutes

        val health = when {
            sst == null && !hasAuthoritativeQuality -> SystemHealth.MISSING
            isStale -> SystemHealth.STALE
            missing.isNotEmpty() -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        val tempHeader = sst?.let {
            "${UnitConverter.formatTempValue(it, unitSystem, decimals = 1)} ${unitSystem.tempUnitLabel} SST"
        } ?: "SST unavailable"

        return SystemAssessment(
            system = IntelligenceSystemType.WATER,
            health = health,
            summary = "$tempHeader · $qualitySummary",
            provenance = reading.provenance.copy(
                qualityStatus = if (isStale) QualityStatus.STALE else reading.provenance.qualityStatus,
            ),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
