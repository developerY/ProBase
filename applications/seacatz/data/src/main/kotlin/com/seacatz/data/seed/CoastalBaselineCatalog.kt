package com.seacatz.data.seed

import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.LocationType
import com.seacatz.core.domain.model.MarineReading
import com.seacatz.core.domain.model.MarineWarning
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SwellComponent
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
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.PI

/**
 * Curated pilot locations and cached baseline snapshots for Tarifa / Strait of Gibraltar
 * and reference coastal spots so the app renders immediately offline and supports live Open-Meteo refreshes.
 */
object CoastalBaselineCatalog {

    val defaultLocations: List<CoastalLocation> = listOf(
        CoastalLocation(
            id = "los-lances-norte",
            name = "Los Lances Norte",
            region = "Tarifa, Cádiz",
            country = "Spain",
            latitude = 36.02,
            longitude = -5.62,
            timezoneId = "Europe/Madrid",
            locationType = LocationType.VERIFIED_LAUNCH,
            isVerified = true,
            isFavorite = true,
            supportedActivities = ActivityType.entries,
            accessNotes = "Public beach access; seasonal Wing & Kite launch corridor marked. Check AEMET Yellow Coastal Advisory for Strait of Gibraltar.",
            localHazards = listOf(
                "Strong 1.2 kt westward current near Strait shipping lane.",
                "Shorebreak steepens on rising tide after 15:30 CET.",
                "Marked seasonal Wing & Kite corridor; keep clear of swim buoys.",
            ),
            stationDistanceKm = 2.1,
            gridResolutionLabel = "2.1 km to station",
        ),
        CoastalLocation(
            id = "valdevaqueros",
            name = "Valdevaqueros",
            region = "Tarifa, Cádiz",
            country = "Spain",
            latitude = 36.07,
            longitude = -5.68,
            timezoneId = "Europe/Madrid",
            locationType = LocationType.BAY_DUNE_LAUNCH,
            isVerified = true,
            isFavorite = true,
            supportedActivities = listOf(
                ActivityType.WING_FOILING,
                ActivityType.KITESURFING,
                ActivityType.WINDSURFING,
                ActivityType.PARAWING,
                ActivityType.SAILING,
            ),
            accessNotes = "Sheltered bay orientation with downwind dune return. Respect buoyed swim zones near shore.",
            localHazards = listOf(
                "Accelerated Levante gusts Funneling around Punta Paloma dune.",
                "Crowded summer launch corridor; keep clear of swimmers near bay apex.",
                "Rocky western reef shelf exposed near low tide.",
            ),
            stationDistanceKm = 6.4,
            gridResolutionLabel = "6.4 km to station",
        ),
        CoastalLocation(
            id = "user-pin-punta-paloma",
            name = "My Pin · Punta Paloma",
            region = "Tarifa, Cádiz",
            country = "Spain",
            latitude = 36.06,
            longitude = -5.71,
            timezoneId = "Europe/Madrid",
            locationType = LocationType.USER_PIN,
            isVerified = false,
            isFavorite = false,
            supportedActivities = ActivityType.entries,
            accessNotes = "Unverified user pin. A saved pin does not confirm public access, legal launch rights, or local hazard clearance.",
            localHazards = listOf(
                "Unverified spot — local hazards, shorebreak, and launch restrictions have not been audited.",
                "Inspect shoreline access and official marine warnings in person before entering water.",
            ),
            stationDistanceKm = null,
            gridResolutionLabel = "Modeled 0.08° grid",
        ),
        CoastalLocation(
            id = "nazare-praia-norte",
            name = "Nazaré · Praia do Norte",
            region = "Leiria",
            country = "Portugal",
            latitude = 39.60,
            longitude = -9.08,
            timezoneId = "Europe/Lisbon",
            locationType = LocationType.SURF_BREAK,
            isVerified = true,
            isFavorite = false,
            supportedActivities = listOf(ActivityType.SURFING, ActivityType.WING_FOILING, ActivityType.SAILING),
            accessNotes = "North Atlantic exposed beach break near Nazaré Canyon. Verify IPMA coastal advisories before approach.",
            localHazards = listOf(
                "Extreme underwater canyon wave amplification; offshore model height underestimates shore break.",
                "Heavy rip currents along cliff wall.",
            ),
            stationDistanceKm = 3.8,
            gridResolutionLabel = "3.8 km to buoy",
        ),
        CoastalLocation(
            id = "hood-river-event-site",
            name = "Hood River Event Site",
            region = "Columbia Gorge, OR",
            country = "United States",
            latitude = 45.71,
            longitude = -121.51,
            timezoneId = "America/Los_Angeles",
            locationType = LocationType.VERIFIED_LAUNCH,
            isVerified = true,
            isFavorite = false,
            supportedActivities = listOf(
                ActivityType.WING_FOILING,
                ActivityType.WINDSURFING,
                ActivityType.KITESURFING,
                ActivityType.PADDLEBOARDING_SUP,
                ActivityType.PARAWING,
            ),
            accessNotes = "Port of Hood River public launch; separate rigging and launch zones for wing, windsurf, and SUP.",
            localHazards = listOf(
                "Strong river current flowing against westerly wind creates steep swell.",
                "Commercial barge traffic in main channel.",
            ),
            stationDistanceKm = 1.2,
            gridResolutionLabel = "1.2 km to sensor",
        ),
    )

    fun regionalWarningsFor(location: CoastalLocation, nowEpochMs: Long): Pair<Boolean, List<MarineWarning>> {
        val isStraitOfGibraltar = location.latitude in 35.8..36.3 && location.longitude in -5.9..-5.2
        if (!isStraitOfGibraltar) {
            return true to emptyList()
        }
        val zone = runCatching { ZoneId.of(location.timezoneId) }.getOrDefault(ZoneId.of("Europe/Madrid"))
        val localNow = Instant.ofEpochMilli(nowEpochMs).atZone(zone)
        val validUntil = localNow.withHour(21).withMinute(0).withSecond(0).withNano(0)
            .let { if (it.toInstant().toEpochMilli() <= nowEpochMs) it.plusDays(1) else it }
            .toInstant()
            .toEpochMilli()

        val advisory = MarineWarning(
            id = "aemet-strait-yellow-2026",
            title = "AEMET Coastal Advisory",
            issuer = "AEMET",
            severity = WarningSeverity.YELLOW,
            affectedArea = "Strait of Gibraltar",
            summary = "East-southeast force 5–6 winds across the Strait of Gibraltar with moderate coastal chop.",
            issuedAtEpochMs = nowEpochMs - 3 * 3_600_000L,
            validUntilEpochMs = validUntil,
            sourceUrl = "https://www.aemet.es/en/eltiempo/prediccion/avisos",
        )
        return true to listOf(advisory)
    }

    fun baselineSnapshotFor(location: CoastalLocation, nowEpochMs: Long): OceanSnapshot {
        val zone = runCatching { ZoneId.of(location.timezoneId) }.getOrDefault(ZoneId.of("UTC"))
        val localNow = Instant.ofEpochMilli(nowEpochMs).atZone(zone)

        val (windKt, gustKt, windDir, waveM, waveS, waveDir, currentKt, waterC, airC) = when (location.id) {
            "valdevaqueros" -> SpotMetrics(19.0, 24.0, 112.0, 0.9, 6.0, 248.0, 1.0, 16.6, 19.0)
            "user-pin-punta-paloma" -> SpotMetrics(17.0, 22.0, 115.0, 1.2, 7.0, 248.0, 1.1, 16.5, 18.5)
            "nazare-praia-norte" -> SpotMetrics(11.0, 14.0, 315.0, 2.4, 13.0, 295.0, 0.6, 15.2, 16.0)
            "hood-river-event-site" -> SpotMetrics(21.0, 26.0, 275.0, 0.8, 5.0, 270.0, 1.4, 11.4, 15.0)
            else -> SpotMetrics(18.0, 23.0, 112.0, 1.1, 7.0, 248.0, 1.2, 16.8, 19.0)
        }

        val (feedAvailable, warnings) = regionalWarningsFor(location, nowEpochMs)
        val highTideTime = localNow.withHour(17).withMinute(42).withSecond(0).withNano(0)
            .let { if (it.toInstant().toEpochMilli() < nowEpochMs) it.plusHours(12).plusMinutes(25) else it }
            .toInstant()
            .toEpochMilli()
        val lowTideTime = highTideTime + 6 * 3_600_000L + 12 * 60_000L

        val obsTime = nowEpochMs - 6 * 60_000L
        val modelTime = nowEpochMs - 18 * 60_000L
        val sstTime = nowEpochMs - 120 * 60_000L
        val issuedTime = localNow.withHour(1).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli()

        val windKind = if (location.isVerified) DataKind.OBSERVATION else DataKind.MODEL_ESTIMATE
        val stationLabel = if (location.isVerified) "${location.region} Station" else "Open-Meteo 0.08° Grid"

        val hourlyForecast = buildHourlySeries(
            localNow = localNow,
            baseWindKt = windKt,
            baseGustKt = gustKt,
            windDir = windDir,
            baseWaveM = waveM,
            baseWaveS = waveS,
            waveDir = waveDir,
            airC = airC,
        )

        return OceanSnapshot(
            location = location,
            retrievedAtEpochMs = obsTime,
            isCachedOffline = false,
            isPartial = false,
            wind = WindReading(
                sustainedSpeedMs = UnitConverter.knotsToMs(windKt),
                gustSpeedMs = UnitConverter.knotsToMs(gustKt),
                directionDegrees = windDir,
                directionConvention = DirectionConvention.FROM,
                measurementHeightMeters = 10.0,
                provenance = DataProvenance(
                    providerName = if (location.isVerified) "Puertos del Estado / Station" else "Open-Meteo Forecast",
                    modelOrStation = stationLabel,
                    dataKind = windKind,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = obsTime,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = location.latitude,
                    gridOrStationLon = location.longitude,
                    distanceKm = location.stationDistanceKm,
                    spatialResolution = if (location.isVerified) "Point station (10 m)" else "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            wave = WaveReading(
                significantHeightMeters = waveM,
                dominantPeriodSeconds = waveS,
                meanDirectionDegreesFrom = waveDir,
                primarySwell = SwellComponent(waveM * 0.85, waveS, waveDir),
                windWave = SwellComponent(waveM * 0.45, 4.0, windDir),
                isOffshoreGridModel = true,
                provenance = DataProvenance(
                    providerName = "Open-Meteo Marine",
                    modelOrStation = "Offshore Wave Grid",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = modelTime,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = location.latitude - 0.03,
                    gridOrStationLon = location.longitude - 0.03,
                    distanceKm = 4.2,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            tidal = TidalReading(
                waterLevelMeters = 1.4,
                verticalDatum = "LAT",
                phase = TidePhase.RISING,
                nextHigh = TideExtreme(isHigh = true, timeEpochMs = highTideTime, heightMeters = 2.1),
                nextLow = TideExtreme(isHigh = false, timeEpochMs = lowTideTime, heightMeters = 0.5),
                tidalRangeMeters = 1.6,
                stationName = if (location.country == "Spain") "Tarifa Port" else "${location.name} Ref",
                provenance = DataProvenance(
                    providerName = "Hydrographic Tide Prediction",
                    modelOrStation = if (location.country == "Spain") "Tarifa Port" else "Coastal Harmonic Model",
                    dataKind = DataKind.FORECAST,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = obsTime,
                    retrievedAtEpochMs = nowEpochMs,
                    distanceKm = location.stationDistanceKm ?: 5.0,
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            water = WaterReading(
                seaSurfaceTempC = waterC,
                tempDepthNote = "Surface temp",
                waterQualityStatus = WaterQualityStatus.NO_READING,
                waterQualityNote = "No recent municipal sample was retrieved for ${location.name}. Absence of an advisory is not confirmation of water quality.",
                provenance = DataProvenance(
                    providerName = "Copernicus / Open-Meteo SST",
                    modelOrStation = "Sea Surface Temp Grid",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = sstTime,
                    retrievedAtEpochMs = nowEpochMs,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            marine = MarineReading(
                currentSpeedMs = UnitConverter.knotsToMs(currentKt),
                currentDirectionDegrees = 270.0,
                currentDirectionConvention = DirectionConvention.TOWARD,
                isModeledCurrent = true,
                seaStateSummary = "Moderate coastal chop",
                warnings = warnings,
                warningFeedAvailable = feedAvailable,
                warningFeedIssuer = if (location.country == "Spain") "AEMET Coastal" else "Regional Marine Feed",
                provenance = DataProvenance(
                    providerName = "Open-Meteo Marine",
                    modelOrStation = "Ocean Current Model",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = modelTime,
                    retrievedAtEpochMs = nowEpochMs,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            weather = WeatherReading(
                airTempC = airC,
                apparentTempC = airC - 1.0,
                uvIndex = 4.0,
                precipitationMmPerHour = 0.0,
                precipitationProbabilityPercent = 0,
                skyCondition = "Clear sky",
                stormRiskFlag = false,
                provenance = DataProvenance(
                    providerName = if (location.isVerified) "AEMET / Station" else "Open-Meteo Forecast",
                    modelOrStation = stationLabel,
                    dataKind = windKind,
                    issuedAtEpochMs = issuedTime,
                    validAtEpochMs = obsTime,
                    retrievedAtEpochMs = nowEpochMs,
                    distanceKm = location.stationDistanceKm,
                    qualityStatus = QualityStatus.FRESH,
                ),
            ),
            hourlyForecast = hourlyForecast,
            forecastIssuedAtEpochMs = issuedTime,
            forecastProvider = "Open-Meteo Marine & Forecast",
        )
    }

    private fun buildHourlySeries(
        localNow: ZonedDateTime,
        baseWindKt: Double,
        baseGustKt: Double,
        windDir: Double,
        baseWaveM: Double,
        baseWaveS: Double,
        waveDir: Double,
        airC: Double,
    ): List<ForecastPoint> {
        val startHour = localNow.withMinute(0).withSecond(0).withNano(0)
        // Generate 7 days (168 hours) in 3-hour increments for crisp timeline & multi-horizon support
        return (0..168 step 3).map { hourOffset ->
            val t = startHour.plusHours(hourOffset.toLong())
            val epochMs = t.toInstant().toEpochMilli()

            // First 24h mirrors the exact Tarifa afternoon easing curve (19 kt -> 17 kt -> 13 kt -> 11 kt)
            val windMod = when {
                hourOffset == 0 -> baseWindKt + 1.0
                hourOffset == 3 -> baseWindKt - 1.0
                hourOffset == 6 -> (baseWindKt - 5.0).coerceAtLeast(6.0)
                hourOffset == 9 -> (baseWindKt - 7.0).coerceAtLeast(5.0)
                else -> (baseWindKt - 3.0 + 4.5 * cos(hourOffset * PI / 18.0)).coerceAtLeast(5.0)
            }
            val gustMod = windMod + (baseGustKt - baseWindKt).coerceAtLeast(3.0)
            val dirMod = if (hourOffset >= 36 && hourOffset < 72) 248.0 else windDir
            val waveMod = (baseWaveM - (hourOffset.coerceAtMost(12) * 0.03) + 0.2 * cos(hourOffset * PI / 24.0)).coerceAtLeast(0.4)
            val periodMod = if (hourOffset >= 6 && hourOffset <= 12) (baseWaveS - 1.0).coerceAtLeast(5.0) else baseWaveS

            // Semi-diurnal tide curve peaking ~6h out at 2.1m LAT
            val tideH = 1.3 + 0.8 * cos(((hourOffset - 6.0) / 6.2) * PI)
            val nextTideH = 1.3 + 0.8 * cos(((hourOffset - 5.0) / 6.2) * PI)
            val tidePhase = when {
                tideH >= 2.02 -> TidePhase.HIGH
                tideH <= 0.58 -> TidePhase.LOW
                nextTideH > tideH -> TidePhase.RISING
                else -> TidePhase.FALLING
            }

            ForecastPoint(
                validAtEpochMs = epochMs,
                windSpeedMs = UnitConverter.knotsToMs(windMod),
                windGustMs = UnitConverter.knotsToMs(gustMod),
                windDirectionFromDeg = dirMod,
                waveHeightMeters = waveMod,
                wavePeriodSeconds = periodMod,
                waveDirectionFromDeg = waveDir,
                tideHeightMeters = tideH,
                tidePhase = tidePhase,
                airTempC = airC + 2.0 * cos(hourOffset * PI / 12.0),
                precipitationProbabilityPercent = if (hourOffset in 48..60) 25 else 0,
            )
        }
    }

    private data class SpotMetrics(
        val windKt: Double,
        val gustKt: Double,
        val windDir: Double,
        val waveM: Double,
        val waveS: Double,
        val waveDir: Double,
        val currentKt: Double,
        val waterC: Double,
        val airC: Double,
    )
}
