package com.seacatz.intelligence.weather

import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.model.WeatherReading
import kotlin.math.roundToInt

class WeatherIntelligenceAnalyzer(
    private val staleThresholdMinutes: Long = 120L,
) {
    fun analyze(
        reading: WeatherReading?,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): SystemAssessment {
        if (reading == null) {
            return SystemAssessment(
                system = IntelligenceSystemType.WEATHER,
                health = SystemHealth.MISSING,
                summary = "No atmospheric weather reading supplied.",
                provenance = null,
                missingMetrics = listOf("Air temperature", "Precipitation", "UV index"),
            )
        }

        val findings = mutableListOf<String>()
        val caveats = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val temp = reading.airTempC
        if (temp == null) {
            missing.add("Air temperature")
        } else if (temp < -60.0 || temp > 65.0 || temp.isNaN()) {
            return SystemAssessment(
                system = IntelligenceSystemType.WEATHER,
                health = SystemHealth.INVALID,
                summary = "Invalid air temperature rejected.",
                provenance = reading.provenance.copy(qualityStatus = QualityStatus.INVALID),
            )
        }

        val uv = reading.uvIndex
        if (uv == null) missing.add("UV index")
        val precipProb = reading.precipitationProbabilityPercent
        if (precipProb == null) missing.add("Precipitation probability")

        val tempStr = temp?.let { "${UnitConverter.formatTempValue(it, unitSystem)} ${unitSystem.tempUnitLabel}" } ?: "Temp N/A"
        val uvStr = uv?.let { " · UV ${it.roundToInt()}" } ?: ""
        val precipStr = precipProb?.let { " · $it% precip" } ?: ""

        if (temp != null) {
            findings.add("Air $tempStr${reading.skyCondition?.let { " ($it)" } ?: ""}.")
        }
        if (uv != null) {
            val uvRisk = when {
                uv < 3 -> "Low"
                uv < 6 -> "Moderate"
                uv < 8 -> "High"
                else -> "Very high"
            }
            findings.add("UV Index ${uv.roundToInt()} ($uvRisk exposure).")
        }
        if (precipProb != null) {
            findings.add("Precipitation probability: $precipProb% (forecast estimate, not an official weather warning).")
        }
        if (reading.stormRiskFlag) {
            caveats.add("Convective / storm indicator present in atmospheric feed; check official meteorological warnings.")
        }

        val ageMinutes = reading.provenance.ageMinutes(nowEpochMs)
        val isStale = reading.provenance.qualityStatus == QualityStatus.STALE || ageMinutes > staleThresholdMinutes

        val health = when {
            temp == null -> SystemHealth.MISSING
            isStale -> SystemHealth.STALE
            missing.isNotEmpty() -> SystemHealth.PARTIAL
            else -> SystemHealth.FRESH
        }

        return SystemAssessment(
            system = IntelligenceSystemType.WEATHER,
            health = health,
            summary = "$tempStr$uvStr$precipStr",
            provenance = reading.provenance.copy(
                qualityStatus = if (isStale) QualityStatus.STALE else reading.provenance.qualityStatus,
            ),
            findings = findings,
            caveats = caveats + reading.provenance.caveats,
            missingMetrics = missing,
        )
    }
}
