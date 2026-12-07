package com.seacatz.brain

import com.seacatz.core.domain.model.ActivityAssessmentState
import com.seacatz.core.domain.model.ActivityOutlookState
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.LocationType
import com.seacatz.core.domain.model.MarineReading
import com.seacatz.core.domain.model.MarineWarning
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.TidalReading
import com.seacatz.core.domain.model.TideExtreme
import com.seacatz.core.domain.model.TidePhase
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.WarningSeverity
import com.seacatz.core.domain.model.WaterQualityStatus
import com.seacatz.core.domain.model.WaterReading
import com.seacatz.core.domain.model.WaveReading
import com.seacatz.core.domain.model.WeatherReading
import com.seacatz.core.domain.model.WindReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SeaCatzBrainTest {

    private val now = 1_765_000_000_000L

    private fun sampleLocation() = CoastalLocation(
        id = "los-lances-norte",
        name = "Los Lances Norte",
        region = "Tarifa, Cádiz",
        country = "Spain",
        latitude = 36.02,
        longitude = -5.62,
        timezoneId = "Europe/Madrid",
        locationType = LocationType.VERIFIED_LAUNCH,
        isVerified = true,
    )

    private fun prov(kind: DataKind = DataKind.OBSERVATION) = DataProvenance(
        providerName = "Test",
        modelOrStation = "Tarifa Station",
        dataKind = kind,
        issuedAtEpochMs = now - 600_000L,
        validAtEpochMs = now - 360_000L,
        retrievedAtEpochMs = now,
    )

    private fun sampleSnapshot(
        includeWind: Boolean = true,
        warningFeedAvailable: Boolean = true,
        includeWarning: Boolean = true,
    ): OceanSnapshot {
        val warning = MarineWarning(
            id = "aemet-1",
            title = "AEMET Coastal Advisory",
            issuer = "AEMET",
            severity = WarningSeverity.YELLOW,
            affectedArea = "Strait of Gibraltar",
            summary = "Force 5-6 ESE wind",
            issuedAtEpochMs = now - 3_600_000L,
            validUntilEpochMs = now + 6 * 3_600_000L,
            sourceUrl = "https://www.aemet.es",
        )
        return OceanSnapshot(
            location = sampleLocation(),
            retrievedAtEpochMs = now - 360_000L,
            wind = if (includeWind) {
                WindReading(
                    sustainedSpeedMs = UnitConverter.knotsToMs(18.0),
                    gustSpeedMs = UnitConverter.knotsToMs(23.0),
                    directionDegrees = 112.0,
                    directionConvention = DirectionConvention.FROM,
                    provenance = prov(DataKind.OBSERVATION),
                )
            } else null,
            wave = WaveReading(
                significantHeightMeters = 1.1,
                dominantPeriodSeconds = 7.0,
                meanDirectionDegreesFrom = 248.0,
                provenance = prov(DataKind.MODEL_ESTIMATE),
            ),
            tidal = TidalReading(
                waterLevelMeters = 1.4,
                verticalDatum = "LAT",
                phase = TidePhase.RISING,
                nextHigh = TideExtreme(true, now + 4 * 3_600_000L, 2.1),
                stationName = "Tarifa Port",
                provenance = prov(DataKind.FORECAST),
            ),
            water = WaterReading(
                seaSurfaceTempC = 16.8,
                waterQualityStatus = WaterQualityStatus.NO_READING,
                provenance = prov(DataKind.MODEL_ESTIMATE),
            ),
            marine = MarineReading(
                currentSpeedMs = UnitConverter.knotsToMs(1.2),
                currentDirectionDegrees = 270.0,
                currentDirectionConvention = DirectionConvention.TOWARD,
                warnings = if (includeWarning) listOf(warning) else emptyList(),
                warningFeedAvailable = warningFeedAvailable,
                warningFeedIssuer = "AEMET Coastal",
                provenance = prov(DataKind.MODEL_ESTIMATE),
            ),
            weather = WeatherReading(
                airTempC = 19.0,
                uvIndex = 4.0,
                precipitationProbabilityPercent = 0,
                skyCondition = "Clear sky",
                provenance = prov(DataKind.OBSERVATION),
            ),
            hourlyForecast = listOf(
                ForecastPoint(now, UnitConverter.knotsToMs(19.0), UnitConverter.knotsToMs(24.0), 112.0, 1.1, 7.0, 248.0, 1.5, TidePhase.RISING),
                ForecastPoint(now + 3 * 3_600_000L, UnitConverter.knotsToMs(17.0), UnitConverter.knotsToMs(21.0), 112.0, 1.0, 7.0, 248.0, 1.8, TidePhase.RISING),
                ForecastPoint(now + 6 * 3_600_000L, UnitConverter.knotsToMs(13.0), UnitConverter.knotsToMs(16.0), 112.0, 0.8, 6.0, 248.0, 2.1, TidePhase.HIGH),
                ForecastPoint(now + 9 * 3_600_000L, UnitConverter.knotsToMs(11.0), UnitConverter.knotsToMs(14.0), 90.0, 0.7, 6.0, 248.0, 1.6, TidePhase.FALLING),
            ),
        )
    }

    @Test
    fun `empty rule book returns RULES_NOT_CONFIGURED for every supported activity`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.empty())
        val snapshot = sampleSnapshot()

        ActivityType.entries.forEach { sport ->
            val report = brain.analyze(snapshot, sport, ForecastHorizon.HOURS_24, now)
            assertEquals(ActivityAssessmentState.RULES_NOT_CONFIGURED, report.assessmentState, "Expected RULES_NOT_CONFIGURED for $sport")
            assertEquals(ActivityOutlookState.RULES_NOT_CONFIGURED, report.outlookState)
        }
    }

    @Test
    fun `wing foiling is FAVORABLE while preserving active warning gate and never claiming safe`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.tarifaPilot())
        val report = brain.analyze(sampleSnapshot(), ActivityType.WING_FOILING, ForecastHorizon.HOURS_24, now)

        assertEquals(ActivityAssessmentState.FAVORABLE, report.assessmentState)
        assertEquals(1, report.activeWarnings.size)
        assertEquals("AEMET", report.activeWarnings.first().issuer)
        assertFalse(report.headline.lowercase().contains("safe"))
        assertTrue(report.safetyNotice.contains("not a safety clearance"))
        assertEquals(7, report.perSystemContributions.size)
        assertEquals(6, report.freshSystemsCount) // Water is PARTIAL because quality is missing
    }

    @Test
    fun `parawing returns RULES_NOT_CONFIGURED on Tarifa pilot book`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.tarifaPilot())
        val report = brain.analyze(sampleSnapshot(), ActivityType.PARAWING, ForecastHorizon.HOURS_24, now)

        assertEquals(ActivityAssessmentState.RULES_NOT_CONFIGURED, report.assessmentState)
    }

    @Test
    fun `SUP returns UNFAVORABLE in 18 kt wind and 1_2 kt current`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.tarifaPilot())
        val report = brain.analyze(sampleSnapshot(), ActivityType.PADDLEBOARDING_SUP, ForecastHorizon.HOURS_24, now)

        assertEquals(ActivityAssessmentState.UNFAVORABLE, report.assessmentState)
        assertTrue(report.limitingAndMissingDrivers.isNotEmpty())
    }

    @Test
    fun `missing wind reading yields INSUFFICIENT_DATA`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.tarifaPilot())
        val report = brain.analyze(sampleSnapshot(includeWind = false), ActivityType.WING_FOILING, ForecastHorizon.HOURS_24, now)

        assertEquals(ActivityAssessmentState.INSUFFICIENT_DATA, report.assessmentState)
    }

    @Test
    fun `unavailable warning feed explicitly warns user never to infer safety`() {
        val brain = SeaCatzBrain(ruleBook = ActivityRuleBook.tarifaPilot())
        val report = brain.analyze(
            sampleSnapshot(warningFeedAvailable = false, includeWarning = false),
            ActivityType.WING_FOILING,
            ForecastHorizon.HOURS_24,
            now,
        )
        assertFalse(report.warningFeedAvailable)
        assertTrue(report.safetyNotice.contains("Never infer safety"))
    }
}
