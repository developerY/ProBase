package com.seacatz.brain

import com.seacatz.core.domain.model.ActivityAssessmentState
import com.seacatz.core.domain.model.ActivityOutlookState
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.BrainReport
import com.seacatz.core.domain.model.ContributionRating
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemContribution
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.TidePhase
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.intelligence.forecast.ForecastIntelligenceAnalyzer
import com.seacatz.intelligence.marine.MarineIntelligenceAnalyzer
import com.seacatz.intelligence.tidal.TidalIntelligenceAnalyzer
import com.seacatz.intelligence.water.WaterIntelligenceAnalyzer
import com.seacatz.intelligence.wave.WaveIntelligenceAnalyzer
import com.seacatz.intelligence.weather.WeatherIntelligenceAnalyzer
import com.seacatz.intelligence.wind.WindIntelligenceAnalyzer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Deterministic SeaCatz Brain orchestration & explanation layer.
 * Pure Kotlin/JVM: no Android, network, database, or generative AI dependencies.
 */
class SeaCatzBrain(
    private val ruleBook: ActivityRuleBook = ActivityRuleBook.tarifaPilot(),
    private val windAnalyzer: WindIntelligenceAnalyzer = WindIntelligenceAnalyzer(),
    private val waveAnalyzer: WaveIntelligenceAnalyzer = WaveIntelligenceAnalyzer(),
    private val tidalAnalyzer: TidalIntelligenceAnalyzer = TidalIntelligenceAnalyzer(),
    private val waterAnalyzer: WaterIntelligenceAnalyzer = WaterIntelligenceAnalyzer(),
    private val marineAnalyzer: MarineIntelligenceAnalyzer = MarineIntelligenceAnalyzer(),
    private val weatherAnalyzer: WeatherIntelligenceAnalyzer = WeatherIntelligenceAnalyzer(),
    private val forecastAnalyzer: ForecastIntelligenceAnalyzer = ForecastIntelligenceAnalyzer(),
) {
    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun analyze(
        snapshot: OceanSnapshot,
        activity: ActivityType,
        horizon: ForecastHorizon,
        nowEpochMs: Long,
        unitSystem: UnitSystem = UnitSystem.NAUTICAL_METRIC,
    ): BrainReport {
        val location = snapshot.location
        val zone = runCatching { ZoneId.of(location.timezoneId) }.getOrDefault(ZoneId.of("UTC"))
        val zoneShort = Instant.ofEpochMilli(nowEpochMs).atZone(zone).format(DateTimeFormatter.ofPattern("zzz"))

        // 1. Run Systems 1–6
        val windAssessment = windAnalyzer.analyze(snapshot.wind, nowEpochMs, unitSystem)
        val waveAssessment = waveAnalyzer.analyze(snapshot.wave, nowEpochMs, unitSystem)
        val tidalAssessment = tidalAnalyzer.analyze(snapshot.tidal, nowEpochMs, location.timezoneId, unitSystem)
        val waterAssessment = waterAnalyzer.analyze(snapshot.water, nowEpochMs, unitSystem)
        val marineAssessment = marineAnalyzer.analyze(snapshot.marine, nowEpochMs, unitSystem)
        val weatherAssessment = weatherAnalyzer.analyze(snapshot.weather, nowEpochMs, unitSystem)

        // 2. Run System 7 (Forecast Intelligence)
        val forecastResult = forecastAnalyzer.analyze(
            points = snapshot.hourlyForecast,
            horizon = horizon,
            nowEpochMs = nowEpochMs,
            issuedAtEpochMs = snapshot.forecastIssuedAtEpochMs,
            providerName = snapshot.forecastProvider,
            timezoneId = location.timezoneId,
            unitSystem = unitSystem,
        )
        val forecastHealth = if (forecastResult.evaluatedPoints >= 2) SystemHealth.FRESH else SystemHealth.MISSING
        val forecastAssessment = SystemAssessment(
            system = IntelligenceSystemType.FORECAST,
            health = forecastHealth,
            summary = forecastResult.summary,
            provenance = null,
            findings = forecastResult.perSystemTrends.map { it.description },
            caveats = forecastResult.caveats,
        )

        val allSystemAssessments = listOf(
            windAssessment,
            waveAssessment,
            tidalAssessment,
            waterAssessment,
            marineAssessment,
            weatherAssessment,
            forecastAssessment,
        )
        val freshSystemsCount = allSystemAssessments.count { it.health == SystemHealth.FRESH }

        // 3. Apply Warning Gate (never overridden by sport suitability)
        val warningFeedAvailable = snapshot.marine?.warningFeedAvailable ?: false
        val activeWarnings = snapshot.marine?.warnings
            ?.filter { it.validUntilEpochMs >= nowEpochMs }
            .orEmpty()

        val safetyNotice = if (!warningFeedAvailable) {
            "Safety notice: Official warning feed was not retrieved. Never infer safety from missing warnings; check local authorities."
        } else {
            "Safety notice: A favorable assessment is guidance only, not a safety clearance. Inspect local hazards and official warnings."
        }

        // 4. Resolve versioned activity rule profile
        val profile = ruleBook.profileFor(activity)
        val provenanceSources = buildProvenanceSummary(snapshot, profile)

        if (profile == null) {
            return BrainReport(
                locationId = location.id,
                locationName = location.name,
                activity = activity,
                generatedAtEpochMs = nowEpochMs,
                assessmentState = ActivityAssessmentState.RULES_NOT_CONFIGURED,
                headline = "Rules not configured",
                summary = "No reviewed ${activity.displayName} rule set is configured for ${location.name} yet. Inspect Wind, Wave, and Marine cards directly.",
                outlookState = ActivityOutlookState.RULES_NOT_CONFIGURED,
                outlookSummary = "Sport outlook requires a reviewed ${activity.displayName} rule set.",
                bestWindowLabel = null,
                freshSystemsCount = freshSystemsCount,
                positiveDrivers = emptyList(),
                limitingAndMissingDrivers = buildMissingDrivers(allSystemAssessments, activeWarnings, warningFeedAvailable) +
                    "No reviewed rule profile exists for ${activity.displayName}.",
                systemAssessments = allSystemAssessments,
                perSystemContributions = buildUnconfiguredContributions(allSystemAssessments),
                forecastResult = forecastResult,
                activeWarnings = activeWarnings,
                warningFeedAvailable = warningFeedAvailable,
                safetyNotice = safetyNotice,
                ruleSetId = "Unconfigured",
                ruleSetVersion = "none",
                provenanceSummary = provenanceSources,
            )
        }

        // 5. Evaluate current snapshot against deterministic sport rules
        val windSpeed = snapshot.wind?.sustainedSpeedMs
        val windGust = snapshot.wind?.gustSpeedMs
        val windDir = snapshot.wind?.directionDegrees
        val waveHeight = snapshot.wave?.significantHeightMeters
        val wavePeriod = snapshot.wave?.dominantPeriodSeconds
        val currentSpeed = snapshot.marine?.currentSpeedMs
        val currentDir = snapshot.marine?.currentDirectionDegrees

        val hasRequiredWind = windSpeed != null && windAssessment.health != SystemHealth.INVALID
        val hasRequiredWave = !profile.requiresWaveData || (waveHeight != null && waveAssessment.health != SystemHealth.INVALID)

        if (!hasRequiredWind || !hasRequiredWave) {
            return BrainReport(
                locationId = location.id,
                locationName = location.name,
                activity = activity,
                generatedAtEpochMs = nowEpochMs,
                assessmentState = ActivityAssessmentState.INSUFFICIENT_DATA,
                headline = "Insufficient condition data",
                summary = "Required readings for ${activity.displayName} are missing or invalid. Inspect available condition cards directly.",
                outlookState = ActivityOutlookState.INSUFFICIENT_DATA,
                outlookSummary = "Cannot determine sport outlook without core current readings.",
                bestWindowLabel = null,
                freshSystemsCount = freshSystemsCount,
                positiveDrivers = emptyList(),
                limitingAndMissingDrivers = buildMissingDrivers(allSystemAssessments, activeWarnings, warningFeedAvailable),
                systemAssessments = allSystemAssessments,
                perSystemContributions = buildUnconfiguredContributions(allSystemAssessments),
                forecastResult = forecastResult,
                activeWarnings = activeWarnings,
                warningFeedAvailable = warningFeedAvailable,
                safetyNotice = safetyNotice,
                ruleSetId = profile.ruleSetId,
                ruleSetVersion = profile.version,
                provenanceSummary = provenanceSources,
            )
        }

        val positiveDrivers = mutableListOf<String>()
        val limitingDrivers = mutableListOf<String>()
        var hasUnfavorable = false
        var hasMixed = false

        val windText = "${UnitConverter.formatSpeedValue(windSpeed!!, unitSystem)} ${unitSystem.windUnitLabel}"
        val windCompass = windDir?.let { " ${UnitConverter.degreesToCompass(it)} (from)" } ?: ""
        val prefMin = UnitConverter.formatSpeedValue(profile.preferredWindRangeMs.start, unitSystem)
        val prefMax = UnitConverter.formatSpeedValue(profile.preferredWindRangeMs.endInclusive, unitSystem)

        // Wind rule evaluation
        val windRating: Pair<String, ContributionRating> = when {
            windSpeed in profile.preferredWindRangeMs -> {
                positiveDrivers.add("Wind $windText$windCompass sits inside $prefMin–$prefMax ${unitSystem.windUnitLabel} preferred range.")
                "Preferred" to ContributionRating.PREFERRED
            }
            windSpeed in profile.acceptableWindRangeMs -> {
                hasMixed = true
                limitingDrivers.add("Wind $windText$windCompass is outside preferred $prefMin–$prefMax ${unitSystem.windUnitLabel} band.")
                "Marginal" to ContributionRating.WATCH
            }
            else -> {
                hasUnfavorable = true
                val reason = if (profile.prefersLowWind) {
                    "Wind $windText exceeds ${activity.shortName} threshold ($prefMax ${unitSystem.windUnitLabel})."
                } else {
                    "Wind $windText is outside acceptable ${activity.shortName} range."
                }
                limitingDrivers.add(reason)
                "Outside range" to ContributionRating.LIMITING
            }
        }

        // Gust spread check
        if (windGust != null && windGust - windSpeed > profile.maxGustSpreadMs) {
            hasMixed = true
            limitingDrivers.add(
                "Gust spread (${UnitConverter.formatSpeedValue(windGust, unitSystem)} ${unitSystem.windUnitLabel} gusts) exceeds steady threshold."
            )
        }

        // Wave rule evaluation
        val waveRating: Pair<String, ContributionRating> = when {
            waveHeight == null -> {
                limitingDrivers.add("Wave height not supplied.")
                "Missing" to ContributionRating.MISSING
            }
            waveHeight > profile.maxAcceptableWaveHeightM -> {
                hasUnfavorable = true
                limitingDrivers.add(
                    "Wave height ${UnitConverter.formatHeightValue(waveHeight, unitSystem)} ${unitSystem.waveUnitLabel} exceeds ${activity.shortName} limit."
                )
                "Too large" to ContributionRating.LIMITING
            }
            waveHeight < profile.minPreferredWaveHeightM -> {
                hasMixed = true
                limitingDrivers.add(
                    "Wave height ${UnitConverter.formatHeightValue(waveHeight, unitSystem)} ${unitSystem.waveUnitLabel} below preferred swell size."
                )
                "Small" to ContributionRating.WATCH
            }
            profile.minPreferredWavePeriodS > 0.0 && (wavePeriod == null || wavePeriod < profile.minPreferredWavePeriodS) -> {
                hasMixed = true
                limitingDrivers.add(
                    "Short ${wavePeriod?.roundToInt() ?: 0} s wave period crossed by wind chop reduces clean surf faces."
                )
                "Short period" to ContributionRating.WATCH
            }
            waveHeight <= profile.maxPreferredWaveHeightM -> {
                "Manageable" to ContributionRating.MANAGEABLE
            }
            else -> {
                hasMixed = true
                "Choppy" to ContributionRating.WATCH
            }
        }

        // Tide rule evaluation
        val tidalRating: Pair<String, ContributionRating> = when {
            snapshot.tidal?.waterLevelMeters == null -> "Missing" to ContributionRating.MISSING
            snapshot.tidal!!.phase == TidePhase.RISING -> {
                val h = UnitConverter.formatHeightValue(snapshot.tidal!!.waterLevelMeters!!, unitSystem)
                val datum = snapshot.tidal!!.verticalDatum ?: ""
                positiveDrivers.add("Rising tide ($h ${unitSystem.waveUnitLabel} $datum) provides clean launch depth.")
                "Preferred" to ContributionRating.PREFERRED
            }
            else -> "Acceptable" to ContributionRating.MANAGEABLE
        }

        // Water quality / temp evaluation
        val waterRating: Pair<String, ContributionRating> = when (waterAssessment.health) {
            SystemHealth.FRESH -> "Clear" to ContributionRating.CLEAR
            SystemHealth.PARTIAL -> {
                limitingDrivers.add("Water quality: No current authoritative reading supplied.")
                "Partial" to ContributionRating.PARTIAL
            }
            else -> {
                limitingDrivers.add("Water temperature and quality readings unavailable.")
                "Missing" to ContributionRating.MISSING
            }
        }

        // Marine current & advisory evaluation
        val marineRating: Pair<String, ContributionRating> = when {
            currentSpeed == null -> "Missing" to ContributionRating.MISSING
            currentSpeed > profile.maxPreferredCurrentMs -> {
                val cText = "${UnitConverter.formatCurrentValue(currentSpeed, unitSystem)} ${unitSystem.windUnitLabel}"
                val cDir = currentDir?.let { " ${UnitConverter.degreesToCompass(it)} (toward)" } ?: ""
                limitingDrivers.add("Marine current $cText$cDir increases downwind drift.")
                if (profile.prefersLowWind) {
                    hasUnfavorable = true
                    "Strong drift" to ContributionRating.LIMITING
                } else {
                    "Watch drift" to ContributionRating.WATCH
                }
            }
            else -> "Moderate" to ContributionRating.MANAGEABLE
        }

        // Weather evaluation
        val weatherRating: Pair<String, ContributionRating> = when {
            snapshot.weather?.stormRiskFlag == true -> {
                hasUnfavorable = true
                limitingDrivers.add("Storm / convective risk flagged in atmospheric feed.")
                "Storm risk" to ContributionRating.LIMITING
            }
            weatherAssessment.health == SystemHealth.FRESH -> "Clear" to ContributionRating.CLEAR
            weatherAssessment.health == SystemHealth.PARTIAL -> "Partial" to ContributionRating.PARTIAL
            else -> "Missing" to ContributionRating.MISSING
        }

        val currentState = when {
            hasUnfavorable -> ActivityAssessmentState.UNFAVORABLE
            hasMixed -> ActivityAssessmentState.MIXED
            else -> ActivityAssessmentState.FAVORABLE
        }

        // 6. Evaluate forecast timeline steps for sport-specific outlook & best window
        val windowEndMs = nowEpochMs + horizon.hours * 3_600_000L
        val horizonPoints = snapshot.hourlyForecast
            .filter { it.validAtEpochMs in (nowEpochMs - 3_600_000L)..windowEndMs }
            .sortedBy { it.validAtEpochMs }

        val stepAssessments = horizonPoints.associate { point ->
            point.validAtEpochMs to evaluateForecastPoint(point, profile)
        }

        val outlookState = computeOutlookState(horizonPoints.mapNotNull { stepAssessments[it.validAtEpochMs] })
        val bestWindowLabel = computeBestWindow(horizonPoints, stepAssessments, zone, zoneShort)

        val forecastContributionRating = when (outlookState) {
            ActivityOutlookState.IMPROVING -> "Improving" to ContributionRating.PREFERRED
            ActivityOutlookState.DETERIORATING -> "Deteriorating" to ContributionRating.WATCH
            ActivityOutlookState.STABLE -> "Stable" to ContributionRating.MANAGEABLE
            ActivityOutlookState.VARIABLE -> "Variable" to ContributionRating.WATCH
            else -> "Insufficient" to ContributionRating.MISSING
        }

        val forecastLine = forecastResult.perSystemTrends.firstOrNull()?.description ?: forecastResult.summary

        val contributions = listOf(
            SystemContribution(IntelligenceSystemType.WIND, windAssessment.summary, windRating.first, windRating.second),
            SystemContribution(IntelligenceSystemType.WAVE, waveAssessment.summary, waveRating.first, waveRating.second),
            SystemContribution(IntelligenceSystemType.TIDAL, tidalAssessment.summary, tidalRating.first, tidalRating.second),
            SystemContribution(IntelligenceSystemType.WATER, waterAssessment.summary, waterRating.first, waterRating.second),
            SystemContribution(IntelligenceSystemType.MARINE, marineAssessment.summary, marineRating.first, marineRating.second),
            SystemContribution(IntelligenceSystemType.WEATHER, weatherAssessment.summary, weatherRating.first, weatherRating.second),
            SystemContribution(IntelligenceSystemType.FORECAST, forecastLine, forecastContributionRating.first, forecastContributionRating.second),
        )

        val headline = buildHeadline(activity, currentState, activeWarnings.isNotEmpty())
        val summary = buildSummary(
            activity = activity,
            state = currentState,
            windText = windText,
            windCompass = windCompass,
            waveHeight = waveHeight,
            wavePeriod = wavePeriod,
            currentSpeed = currentSpeed,
            unitSystem = unitSystem,
            bestWindowLabel = bestWindowLabel,
            activeWarnings = activeWarnings,
            outlookState = outlookState,
        )

        val outlookSummary = buildOutlookSummary(
            activity = activity,
            forecastSummary = forecastResult.summary,
            outlookState = outlookState,
            currentState = currentState,
        )

        return BrainReport(
            locationId = location.id,
            locationName = location.name,
            activity = activity,
            generatedAtEpochMs = nowEpochMs,
            assessmentState = currentState,
            headline = headline,
            summary = summary,
            outlookState = outlookState,
            outlookSummary = outlookSummary,
            bestWindowLabel = bestWindowLabel,
            freshSystemsCount = freshSystemsCount,
            positiveDrivers = positiveDrivers,
            limitingAndMissingDrivers = limitingDrivers,
            systemAssessments = allSystemAssessments,
            perSystemContributions = contributions,
            forecastResult = forecastResult,
            activeWarnings = activeWarnings,
            warningFeedAvailable = warningFeedAvailable,
            safetyNotice = safetyNotice,
            ruleSetId = profile.ruleSetId,
            ruleSetVersion = profile.version,
            provenanceSummary = provenanceSources,
            stepAssessments = stepAssessments,
        )
    }

    private fun evaluateForecastPoint(
        point: ForecastPoint,
        profile: ActivityRuleProfile,
    ): ActivityAssessmentState {
        val w = point.windSpeedMs ?: return ActivityAssessmentState.INSUFFICIENT_DATA
        val h = point.waveHeightMeters
        if (profile.requiresWaveData && h == null) return ActivityAssessmentState.INSUFFICIENT_DATA

        val windUnfavorable = w !in profile.acceptableWindRangeMs
        val waveUnfavorable = h != null && h > profile.maxAcceptableWaveHeightM
        if (windUnfavorable || waveUnfavorable) return ActivityAssessmentState.UNFAVORABLE

        val windPreferred = w in profile.preferredWindRangeMs
        val wavePreferred = h == null || (h >= profile.minPreferredWaveHeightM && h <= profile.maxPreferredWaveHeightM)
        val periodPreferred = profile.minPreferredWavePeriodS <= 0.0 ||
            (point.wavePeriodSeconds != null && point.wavePeriodSeconds!! >= profile.minPreferredWavePeriodS)

        return if (windPreferred && wavePreferred && periodPreferred) {
            ActivityAssessmentState.FAVORABLE
        } else {
            ActivityAssessmentState.MIXED
        }
    }

    private fun computeOutlookState(states: List<ActivityAssessmentState>): ActivityOutlookState {
        val valid = states.filter {
            it != ActivityAssessmentState.INSUFFICIENT_DATA && it != ActivityAssessmentState.RULES_NOT_CONFIGURED
        }
        if (valid.size < 2) return ActivityOutlookState.INSUFFICIENT_DATA

        fun rank(s: ActivityAssessmentState): Int = when (s) {
            ActivityAssessmentState.FAVORABLE -> 2
            ActivityAssessmentState.MIXED -> 1
            ActivityAssessmentState.UNFAVORABLE -> 0
            else -> -1
        }

        val ranks = valid.map(::rank)
        var improved = false
        var deteriorated = false
        for (i in 1 until ranks.size) {
            if (ranks[i] > ranks[i - 1]) improved = true
            if (ranks[i] < ranks[i - 1]) deteriorated = true
        }
        return when {
            improved && deteriorated -> ActivityOutlookState.VARIABLE
            improved -> ActivityOutlookState.IMPROVING
            deteriorated -> ActivityOutlookState.DETERIORATING
            else -> ActivityOutlookState.STABLE
        }
    }

    private fun computeBestWindow(
        points: List<ForecastPoint>,
        stepAssessments: Map<Long, ActivityAssessmentState>,
        zone: ZoneId,
        zoneShort: String,
    ): String? {
        val favorablePoints = points.filter { stepAssessments[it.validAtEpochMs] == ActivityAssessmentState.FAVORABLE }
        if (favorablePoints.isEmpty()) return null
        val start = Instant.ofEpochMilli(favorablePoints.first().validAtEpochMs).atZone(zone).format(hourFormatter)
        val end = Instant.ofEpochMilli(favorablePoints.last().validAtEpochMs).atZone(zone).format(hourFormatter)
        return if (start == end) "$start $zoneShort" else "$start–$end $zoneShort"
    }

    private fun buildHeadline(
        activity: ActivityType,
        state: ActivityAssessmentState,
        hasActiveWarning: Boolean,
    ): String = when (state) {
        ActivityAssessmentState.FAVORABLE -> when {
            activity == ActivityType.SAILING && hasActiveWarning -> "Favorable breeze, active advisory"
            activity == ActivityType.WING_FOILING -> "Favorable window"
            else -> "Favorable wind range"
        }
        ActivityAssessmentState.MIXED -> "Mixed surface conditions"
        ActivityAssessmentState.UNFAVORABLE -> if (activity == ActivityType.PADDLEBOARDING_SUP) {
            "Unfavorable wind & chop"
        } else {
            "Unfavorable conditions"
        }
        ActivityAssessmentState.INSUFFICIENT_DATA -> "Insufficient data"
        ActivityAssessmentState.RULES_NOT_CONFIGURED -> "Rules not configured"
    }

    private fun buildSummary(
        activity: ActivityType,
        state: ActivityAssessmentState,
        windText: String,
        windCompass: String,
        waveHeight: Double?,
        wavePeriod: Double?,
        currentSpeed: Double?,
        unitSystem: UnitSystem,
        bestWindowLabel: String?,
        activeWarnings: List<com.seacatz.core.domain.model.MarineWarning>,
        outlookState: ActivityOutlookState,
    ): String {
        val waveText = waveHeight?.let {
            "${UnitConverter.formatHeightValue(it, unitSystem)} ${unitSystem.waveUnitLabel}"
        } ?: "unknown wave"
        val periodText = wavePeriod?.let { " at ${it.roundToInt()} s" } ?: ""
        return when (state) {
            ActivityAssessmentState.FAVORABLE -> {
                val windowPhrase = bestWindowLabel?.let { " Window: $it." } ?: ""
                val warningPhrase = activeWarnings.firstOrNull()?.let {
                    " ${it.issuer} ${it.severity.badgeLabel.lowercase().replaceFirstChar { c -> c.uppercase() }} advisory active."
                } ?: ""
                "Steady $windText$windCompass wind with $waveText sea state fits configured ${activity.displayName} criteria.$windowPhrase$warningPhrase Suitability is not a safety clearance."
            }
            ActivityAssessmentState.MIXED -> {
                "$waveText swell$periodText is crossed by $windText$windCompass wind. Review limiting drivers before heading out."
            }
            ActivityAssessmentState.UNFAVORABLE -> {
                val currentText = currentSpeed?.let {
                    " and ${UnitConverter.formatCurrentValue(it, unitSystem)} ${unitSystem.windUnitLabel} current"
                } ?: ""
                val trendHint = if (outlookState == ActivityOutlookState.IMPROVING) " Conditions improve later in the forecast." else ""
                "$windText wind$currentText exceed configured ${activity.shortName} thresholds.$trendHint"
            }
            else -> "Inspect individual ocean cards directly."
        }
    }

    private fun buildOutlookSummary(
        activity: ActivityType,
        forecastSummary: String,
        outlookState: ActivityOutlookState,
        currentState: ActivityAssessmentState,
    ): String {
        return "$forecastSummary ${activity.displayName} outlook: ${outlookState.label} (currently ${currentState.badgeLabel.lowercase().replaceFirstChar { it.uppercase() }})."
    }

    private fun buildMissingDrivers(
        assessments: List<SystemAssessment>,
        activeWarnings: List<com.seacatz.core.domain.model.MarineWarning>,
        warningFeedAvailable: Boolean,
    ): List<String> = buildList {
        if (!warningFeedAvailable) {
            add("Official warning feed not supplied; verify with local authorities.")
        } else if (activeWarnings.isNotEmpty()) {
            add("${activeWarnings.size} active official warning(s) apply to this coast.")
        }
        assessments.forEach { a ->
            if (a.missingMetrics.isNotEmpty()) {
                add("${a.system.displayName}: missing ${a.missingMetrics.joinToString(", ")}.")
            }
        }
    }

    private fun buildUnconfiguredContributions(assessments: List<SystemAssessment>): List<SystemContribution> =
        assessments.map { assessment ->
            val rating = when (assessment.health) {
                SystemHealth.MISSING -> "Missing" to ContributionRating.MISSING
                SystemHealth.PARTIAL -> "Partial" to ContributionRating.PARTIAL
                SystemHealth.STALE -> "Stale" to ContributionRating.WATCH
                else -> "No rules" to ContributionRating.UNCONFIGURED
            }
            SystemContribution(
                system = assessment.system,
                detailLine = assessment.summary,
                ratingLabel = rating.first,
                rating = rating.second,
            )
        }

    private fun buildProvenanceSummary(
        snapshot: OceanSnapshot,
        profile: ActivityRuleProfile?,
    ): String {
        val sources = listOfNotNull(
            snapshot.wind?.provenance?.let { "${it.modelOrStation} (${it.dataKind.badgeLabel})" },
            snapshot.wave?.provenance?.let { "${it.providerName} ${it.spatialResolution ?: ""} (${it.dataKind.badgeLabel})".trim() },
            snapshot.marine?.warningFeedIssuer?.let { "$it Feed" },
        ).distinct().joinToString(", ")
        val ruleLabel = profile?.let { "${it.ruleSetId} ${it.version}" } ?: "no rule set configured"
        return "Evaluated deterministically by SeaCatz Brain v0.2.0 using rule set $ruleLabel. Sources: ${sources.ifBlank { "local cache" }}."
    }
}
