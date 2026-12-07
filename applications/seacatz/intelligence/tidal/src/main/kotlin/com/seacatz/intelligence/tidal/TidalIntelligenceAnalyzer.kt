package com.seacatz.intelligence.tidal

import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.TidalReading
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class TidalIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 180L,
) {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun analyze(
        reading: TidalReading?,
        nowEpochMs: Long,
        timezoneId: String = "UTC",
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.TIDAL,
                health = SystemHealth.MISSING,
                summary = "No tidal prediction or station reading supplied.",
                provenance = null,
                missingMetrics = listOf("Water level", "Vertical datum", "Next high/low tide"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val level = reading.waterLevelMeters
        val datum = reading.verticalDatum?.takeIf { it.isNotBlank() }

        if (level == null) {
            missing.add("Water level")
        } else if (level < -15.0 || level > 25.0 || level.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.TIDAL,
                health = SystemHealth.INVALID,
                summary = "Invalid tide level rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
            )
        }

        if (datum == null) {
            missing.add("Vertical datum")
            caveats.add("Tide height without vertical datum is incomplete; verify with official tide tables.")
        }

        caveats.add("Tide models do not replace official hydrographic tide tables or navigation products.")

        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("UTC"))
        val levelText = level?.let {
            val h = UnitConverter.formatHeightValue(it, unitSystem)
            val d = datum?.let { " $it" } ?: ""
            "$h ${unitSystem.waveUnitLabel}$d"
        } ?: "Not available"

        val nextExtremeText = when {
            reading.nextHigh != null && (reading.nextLow == null || reading.nextHigh!!.timeEpochMs <= reading.nextLow!!.timeEpochMs) -> {
                val timeStr = Instant.ofEpochMilli(reading.nextHigh!!.timeEpochMs).atZone(zone).format(timeFormatter)
                findings.add("Next High tide at $timeStr (${UnitConverter.formatHeightValue(reading.nextHigh!!.heightMeters, unitSystem)} ${unitSystem.waveUnitLabel})")
                " · High $timeStr"
            }
            reading.nextLow != null -> {
                val timeStr = Instant.ofEpochMilli(reading.nextLow!!.timeEpochMs).atZone(zone).format(timeFormatter)
                findings.add("Next Low tide at $timeStr (${UnitConverter.formatHeightValue(reading.nextLow!!.heightMeters, unitSystem)} ${unitSystem.waveUnitLabel})")
                " · Low $timeStr"
            }
            else -> {
                missing.add("Next high/low tide timing")
                ""
            }
        }

        reading.stationName?.let { station ->
            val dist = reading.provenance.distanceKm?.let { " (${UnitConverter.formatDistance(it, unitSystem)})" } ?: ""
            findings.add("Reference station: $station$dist")
        }

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE || ageMinutes > staleThresholdMinutes

        val health = when {
            level == null -> SystemHealth.MISSING
            isStale -> SystemHealth.STALE
            datum == null || missing.isNotEmpty() -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        return SystemAssessment(
            system = IntelligenceSystemType.TIDAL,
            health = health,
            summary = "$levelText ${reading.phase.label}$nextExtremeText",
            provenance = reading.provenance.copy(
                qualityStatus = if (isStale) QualityStatus.STALE else reading.provenance.qualityStatus,
            ),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
