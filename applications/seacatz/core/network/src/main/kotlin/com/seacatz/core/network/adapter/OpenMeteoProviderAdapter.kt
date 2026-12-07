package com.seacatz.core.network.adapter

import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.DataProvenance
import com.seacatz.core.domain.model.DirectionConvention
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.MarineReading
import com.seacatz.core.domain.model.MarineWarning
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.QualityStatus
import com.seacatz.core.domain.model.SwellComponent
import com.seacatz.core.domain.model.TidalReading
import com.seacatz.core.domain.model.TideExtreme
import com.seacatz.core.domain.model.TidePhase
import com.seacatz.core.domain.model.WaterQualityStatus
import com.seacatz.core.domain.model.WaterReading
import com.seacatz.core.domain.model.WaveReading
import com.seacatz.core.domain.model.WeatherReading
import com.seacatz.core.domain.model.WindReading
import com.seacatz.core.network.dto.OpenMeteoForecastDto
import com.seacatz.core.network.dto.OpenMeteoMarineDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Provider adapter fetching real atmospheric & marine forecasts from Open-Meteo.
 * Isolates partial failures: if Marine API fails, Atmospheric Wind/Weather still return.
 */
class OpenMeteoProviderAdapter(
    engine: HttpClientEngine = OkHttp.create(),
    private val forecastBaseUrl: String = "https://api.open-meteo.com/v1/forecast",
    private val marineBaseUrl: String = "https://marine-api.open-meteo.com/v1/marine",
) {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = HttpClient(engine) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 10_000
            connectTimeoutMillis = 6_000
            socketTimeoutMillis = 10_000
        }
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = 2)
            exponentialDelay()
        }
    }

    suspend fun fetchOceanSnapshot(
        location: CoastalLocation,
        nowEpochMs: Long,
        regionalWarnings: List<MarineWarning> = emptyList(),
        warningFeedAvailable: Boolean = false,
        warningFeedIssuer: String? = null,
    ): Result<OceanSnapshot> = coroutineScope {
        val weatherDeferred = async {
            runCatching { fetchForecastDto(location.latitude, location.longitude) }
        }
        val marineDeferred = async {
            runCatching { fetchMarineDto(location.latitude, location.longitude) }
        }

        val forecastDto = weatherDeferred.await().getOrNull()
        val marineDto = marineDeferred.await().getOrNull()

        if (forecastDto == null && marineDto == null) {
            return@coroutineScope Result.failure(
                IllegalStateException("Both Open-Meteo Forecast and Marine providers failed."),
            )
        }

        val snapshot = mapToDomainSnapshot(
            location = location,
            forecastDto = forecastDto,
            marineDto = marineDto,
            nowEpochMs = nowEpochMs,
            regionalWarnings = regionalWarnings,
            warningFeedAvailable = warningFeedAvailable,
            warningFeedIssuer = warningFeedIssuer,
        )
        Result.success(snapshot)
    }

    private suspend fun fetchForecastDto(lat: Double, lon: Double): OpenMeteoForecastDto {
        return client.get(forecastBaseUrl) {
            parameter("latitude", lat)
            parameter("longitude", lon)
            parameter("timezone", "GMT")
            parameter("wind_speed_unit", "ms")
            parameter("forecast_days", 7)
            parameter(
                "current",
                "temperature_2m,apparent_temperature,wind_speed_10m,wind_gusts_10m,wind_direction_10m,weather_code,precipitation",
            )
            parameter(
                "hourly",
                "temperature_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,precipitation_probability,uv_index",
            )
        }.body()
    }

    private suspend fun fetchMarineDto(lat: Double, lon: Double): OpenMeteoMarineDto {
        return client.get(marineBaseUrl) {
            parameter("latitude", lat)
            parameter("longitude", lon)
            parameter("timezone", "GMT")
            parameter("forecast_days", 7)
            parameter(
                "current",
                "wave_height,wave_period,wave_direction,swell_wave_height,swell_wave_period,swell_wave_direction," +
                    "wind_wave_height,wind_wave_period,wind_wave_direction,sea_surface_temperature," +
                    "ocean_current_velocity,ocean_current_direction,sea_level_height_msl",
            )
            parameter("hourly", "wave_height,wave_period,wave_direction,sea_level_height_msl")
        }.body()
    }

    internal fun mapToDomainSnapshot(
        location: CoastalLocation,
        forecastDto: OpenMeteoForecastDto?,
        marineDto: OpenMeteoMarineDto?,
        nowEpochMs: Long,
        regionalWarnings: List<MarineWarning>,
        warningFeedAvailable: Boolean,
        warningFeedIssuer: String?,
    ): OceanSnapshot {
        val weatherValidMs = forecastDto?.current?.time?.let(::parseUtcIsoToEpochMs) ?: nowEpochMs
        val marineValidMs = marineDto?.current?.time?.let(::parseUtcIsoToEpochMs) ?: nowEpochMs

        val windReading = forecastDto?.current?.let { cur ->
            WindReading(
                sustainedSpeedMs = cur.windSpeed10mMs,
                gustSpeedMs = cur.windGusts10mMs,
                directionDegrees = cur.windDirection10mDeg,
                directionConvention = DirectionConvention.FROM,
                measurementHeightMeters = 10.0,
                provenance = DataProvenance(
                    providerName = "Open-Meteo Forecast",
                    modelOrStation = "ECMWF / ICON 10m Grid",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = nowEpochMs,
                    validAtEpochMs = weatherValidMs,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = forecastDto.latitude,
                    gridOrStationLon = forecastDto.longitude,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            )
        }

        val weatherReading = forecastDto?.current?.let { cur ->
            val currentIdx = forecastDto.hourly?.time?.indexOfFirst { it == cur.time }?.takeIf { it >= 0 } ?: 0
            val uv = forecastDto.hourly?.uvIndex?.getOrNull(currentIdx)
            val precipProb = forecastDto.hourly?.precipitationProbability?.getOrNull(currentIdx)
            WeatherReading(
                airTempC = cur.temperature2m,
                apparentTempC = cur.apparentTemperature,
                uvIndex = uv,
                precipitationMmPerHour = cur.precipitation,
                precipitationProbabilityPercent = precipProb,
                skyCondition = wmoCodeToSkyLabel(cur.weatherCode),
                stormRiskFlag = (cur.weatherCode ?: 0) >= 95,
                provenance = DataProvenance(
                    providerName = "Open-Meteo Forecast",
                    modelOrStation = "Atmospheric Model Grid",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = nowEpochMs,
                    validAtEpochMs = weatherValidMs,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = forecastDto.latitude,
                    gridOrStationLon = forecastDto.longitude,
                    qualityStatus = QualityStatus.FRESH,
                ),
            )
        }

        val waveReading = marineDto?.current?.let { cur ->
            val primarySwell = if (cur.swellWaveHeightM != null && cur.swellWavePeriodS != null && cur.swellWaveDirectionFromDeg != null) {
                SwellComponent(cur.swellWaveHeightM, cur.swellWavePeriodS, cur.swellWaveDirectionFromDeg)
            } else {
                null
            }
            val windWave = if (cur.windWaveHeightM != null && cur.windWavePeriodS != null && cur.windWaveDirectionFromDeg != null) {
                SwellComponent(cur.windWaveHeightM, cur.windWavePeriodS, cur.windWaveDirectionFromDeg)
            } else {
                null
            }
            WaveReading(
                significantHeightMeters = cur.waveHeightM,
                dominantPeriodSeconds = cur.wavePeriodS,
                meanDirectionDegreesFrom = cur.waveDirectionFromDeg,
                primarySwell = primarySwell,
                windWave = windWave,
                isOffshoreGridModel = true,
                provenance = DataProvenance(
                    providerName = "Open-Meteo Marine",
                    modelOrStation = "Offshore Wave Grid",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = nowEpochMs,
                    validAtEpochMs = marineValidMs,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = marineDto.latitude,
                    gridOrStationLon = marineDto.longitude,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            )
        }

        val tidalReading = marineDto?.current?.let { cur ->
            val hourlyTimes = marineDto.hourly?.time.orEmpty()
            val hourlyLevels = marineDto.hourly?.seaLevelHeightMslM.orEmpty()
            val (phase, nextHigh, nextLow) = deriveTidePhaseAndExtremes(hourlyTimes, hourlyLevels, nowEpochMs)
            TidalReading(
                waterLevelMeters = cur.seaLevelHeightMslM,
                verticalDatum = "MSL (Modeled)",
                phase = phase,
                nextHigh = nextHigh,
                nextLow = nextLow,
                stationName = "Open-Meteo 0.08° Coastal Cell",
                provenance = DataProvenance(
                    providerName = "Open-Meteo Marine",
                    modelOrStation = "Modeled Sea Level (0.08°)",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = nowEpochMs,
                    validAtEpochMs = marineValidMs,
                    retrievedAtEpochMs = nowEpochMs,
                    gridOrStationLat = marineDto.latitude,
                    gridOrStationLon = marineDto.longitude,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.LOW_RESOLUTION,
                    caveats = listOf("Open-Meteo modeled sea-level height (~0.08°) has limited coastal accuracy and is not suitable for navigation."),
                ),
            )
        }

        val waterReading = marineDto?.current?.let { cur ->
            WaterReading(
                seaSurfaceTempC = cur.seaSurfaceTempC,
                tempDepthNote = "Surface temp (SST)",
                waterQualityStatus = WaterQualityStatus.NO_READING,
                waterQualityNote = "No recent municipal sample was retrieved. Absence of an advisory is not confirmation of water quality.",
                provenance = DataProvenance(
                    providerName = "Open-Meteo Marine",
                    modelOrStation = "SST Grid Model",
                    dataKind = DataKind.MODEL_ESTIMATE,
                    issuedAtEpochMs = nowEpochMs,
                    validAtEpochMs = marineValidMs,
                    retrievedAtEpochMs = nowEpochMs,
                    spatialResolution = "0.08° grid",
                    qualityStatus = QualityStatus.FRESH,
                ),
            )
        }

        val marineReading = MarineReading(
            currentSpeedMs = marineDto?.current?.oceanCurrentVelocityMs,
            currentDirectionDegrees = marineDto?.current?.oceanCurrentDirectionDeg,
            currentDirectionConvention = DirectionConvention.TOWARD,
            isModeledCurrent = true,
            warnings = regionalWarnings,
            warningFeedAvailable = warningFeedAvailable,
            warningFeedIssuer = warningFeedIssuer,
            provenance = DataProvenance(
                providerName = "Open-Meteo Marine",
                modelOrStation = "Ocean Current Model",
                dataKind = DataKind.MODEL_ESTIMATE,
                issuedAtEpochMs = nowEpochMs,
                validAtEpochMs = marineValidMs,
                retrievedAtEpochMs = nowEpochMs,
                spatialResolution = "0.08° grid",
                qualityStatus = if (marineDto != null) QualityStatus.FRESH else QualityStatus.MISSING,
            ),
        )

        val hourlyForecast = mergeHourlyForecast(forecastDto, marineDto)

        return OceanSnapshot(
            location = location,
            retrievedAtEpochMs = nowEpochMs,
            isCachedOffline = false,
            isPartial = forecastDto == null || marineDto == null,
            wind = windReading,
            wave = waveReading,
            tidal = tidalReading,
            water = waterReading,
            marine = marineReading,
            weather = weatherReading,
            hourlyForecast = hourlyForecast,
            forecastIssuedAtEpochMs = nowEpochMs,
            forecastProvider = "Open-Meteo Marine & Forecast",
        )
    }

    private fun mergeHourlyForecast(
        forecastDto: OpenMeteoForecastDto?,
        marineDto: OpenMeteoMarineDto?,
    ): List<ForecastPoint> {
        val weatherMap = mutableMapOf<String, Int>()
        forecastDto?.hourly?.time?.forEachIndexed { idx, t -> weatherMap[t] = idx }
        val marineMap = mutableMapOf<String, Int>()
        marineDto?.hourly?.time?.forEachIndexed { idx, t -> marineMap[t] = idx }

        val allTimes = (weatherMap.keys + marineMap.keys).sorted()
        val seaLevels = marineDto?.hourly?.seaLevelHeightMslM.orEmpty()

        return allTimes.mapNotNull { timeStr ->
            val epochMs = parseUtcIsoToEpochMs(timeStr) ?: return@mapNotNull null
            val wIdx = weatherMap[timeStr]
            val mIdx = marineMap[timeStr]

            val tideVal = mIdx?.let { seaLevels.getOrNull(it) }
            val prevTide = mIdx?.let { seaLevels.getOrNull(it - 1) }
            val nextTide = mIdx?.let { seaLevels.getOrNull(it + 1) }
            val phase = when {
                tideVal == null -> TidePhase.UNKNOWN
                prevTide != null && nextTide != null && tideVal >= prevTide && tideVal >= nextTide -> TidePhase.HIGH
                prevTide != null && nextTide != null && tideVal <= prevTide && tideVal <= nextTide -> TidePhase.LOW
                nextTide != null && nextTide > tideVal -> TidePhase.RISING
                nextTide != null && nextTide < tideVal -> TidePhase.FALLING
                else -> TidePhase.UNKNOWN
            }

            ForecastPoint(
                validAtEpochMs = epochMs,
                windSpeedMs = wIdx?.let { forecastDto?.hourly?.windSpeed10mMs?.getOrNull(it) },
                windGustMs = wIdx?.let { forecastDto?.hourly?.windGusts10mMs?.getOrNull(it) },
                windDirectionFromDeg = wIdx?.let { forecastDto?.hourly?.windDirection10mDeg?.getOrNull(it) },
                waveHeightMeters = mIdx?.let { marineDto?.hourly?.waveHeightM?.getOrNull(it) },
                wavePeriodSeconds = mIdx?.let { marineDto?.hourly?.wavePeriodS?.getOrNull(it) },
                waveDirectionFromDeg = mIdx?.let { marineDto?.hourly?.waveDirectionFromDeg?.getOrNull(it) },
                tideHeightMeters = tideVal,
                tidePhase = phase,
                airTempC = wIdx?.let { forecastDto?.hourly?.temperature2m?.getOrNull(it) },
                precipitationProbabilityPercent = wIdx?.let { forecastDto?.hourly?.precipitationProbability?.getOrNull(it) },
            )
        }
    }

    private fun deriveTidePhaseAndExtremes(
        times: List<String>,
        levels: List<Double?>,
        nowEpochMs: Long,
    ): Triple<TidePhase, TideExtreme?, TideExtreme?> {
        if (times.size < 3 || levels.size < 3) return Triple(TidePhase.UNKNOWN, null, null)
        val parsed = times.indices.mapNotNull { i ->
            val t = parseUtcIsoToEpochMs(times[i]) ?: return@mapNotNull null
            val h = levels.getOrNull(i) ?: return@mapNotNull null
            t to h
        }
        if (parsed.size < 3) return Triple(TidePhase.UNKNOWN, null, null)

        val currentIdx = parsed.indexOfFirst { it.first >= nowEpochMs }.takeIf { it >= 0 } ?: 0
        val currentPhase = when {
            currentIdx + 1 < parsed.size && parsed[currentIdx + 1].second > parsed[currentIdx].second -> TidePhase.RISING
            currentIdx + 1 < parsed.size && parsed[currentIdx + 1].second < parsed[currentIdx].second -> TidePhase.FALLING
            else -> TidePhase.UNKNOWN
        }

        var nextHigh: TideExtreme? = null
        var nextLow: TideExtreme? = null
        for (i in (currentIdx.coerceAtLeast(1)) until parsed.size - 1) {
            val prev = parsed[i - 1].second
            val curr = parsed[i].second
            val next = parsed[i + 1].second
            if (nextHigh == null && curr >= prev && curr > next) {
                nextHigh = TideExtreme(isHigh = true, timeEpochMs = parsed[i].first, heightMeters = curr)
            }
            if (nextLow == null && curr <= prev && curr < next) {
                nextLow = TideExtreme(isHigh = false, timeEpochMs = parsed[i].first, heightMeters = curr)
            }
            if (nextHigh != null && nextLow != null) break
        }
        return Triple(currentPhase, nextHigh, nextLow)
    }

    private fun parseUtcIsoToEpochMs(iso: String): Long? = runCatching {
        LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC).toEpochMilli()
    }.getOrNull()

    private fun wmoCodeToSkyLabel(code: Int?): String = when (code) {
        null -> "Unknown"
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog / mist"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Mixed sky"
    }
}
