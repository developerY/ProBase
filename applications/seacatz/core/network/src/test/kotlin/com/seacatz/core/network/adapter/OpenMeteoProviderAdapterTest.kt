package com.seacatz.core.network.adapter

import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.LocationType
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OpenMeteoProviderAdapterTest {

    private val location = CoastalLocation(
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

    private val forecastJson = """
        {
          "latitude": 36.02,
          "longitude": -5.62,
          "timezone": "GMT",
          "current": {
            "time": "2026-12-07T11:00",
            "temperature_2m": 19.2,
            "apparent_temperature": 18.0,
            "wind_speed_10m": 9.3,
            "wind_gusts_10m": 11.8,
            "wind_direction_10m": 112.0,
            "weather_code": 0,
            "precipitation": 0.0
          },
          "hourly": {
            "time": ["2026-12-07T11:00", "2026-12-07T14:00"],
            "temperature_2m": [19.2, 20.0],
            "wind_speed_10m": [9.3, 8.2],
            "wind_gusts_10m": [11.8, 10.5],
            "wind_direction_10m": [112.0, 110.0],
            "precipitation_probability": [0, 5],
            "uv_index": [4.0, 3.5]
          }
        }
    """.trimIndent()

    private val marineJson = """
        {
          "latitude": 36.00,
          "longitude": -5.65,
          "timezone": "GMT",
          "current": {
            "time": "2026-12-07T11:00",
            "wave_height": 1.1,
            "wave_period": 7.0,
            "wave_direction": 248.0,
            "sea_surface_temperature": 16.8,
            "ocean_current_velocity": 0.62,
            "ocean_current_direction": 270.0,
            "sea_level_height_msl": 0.45
          },
          "hourly": {
            "time": ["2026-12-07T11:00", "2026-12-07T14:00"],
            "wave_height": [1.1, 1.0],
            "wave_period": [7.0, 6.5],
            "wave_direction": [248.0, 245.0],
            "sea_level_height_msl": [0.45, 0.85]
          }
        }
    """.trimIndent()

    @Test
    fun `parses both Forecast and Marine APIs into canonical domain snapshot`() = runTest {
        val mockEngine = MockEngine { request ->
            val body = if (request.url.host.contains("marine")) marineJson else forecastJson
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val adapter = OpenMeteoProviderAdapter(engine = mockEngine)
        val result = adapter.fetchOceanSnapshot(location, nowEpochMs = 1_796_641_200_000L)

        assertTrue(result.isSuccess)
        val snapshot = result.getOrThrow()
        assertFalse(snapshot.isPartial)
        assertEquals(9.3, snapshot.wind?.sustainedSpeedMs)
        assertEquals(DataKind.MODEL_ESTIMATE, snapshot.wind?.provenance?.dataKind)
        assertEquals(1.1, snapshot.wave?.significantHeightMeters)
        assertEquals(16.8, snapshot.water?.seaSurfaceTempC)
        assertEquals(0.62, snapshot.marine?.currentSpeedMs)
        assertEquals(2, snapshot.hourlyForecast.size)
    }

    @Test
    fun `isolates partial failure when Marine API returns 500`() = runTest {
        val mockEngine = MockEngine { request ->
            if (request.url.host.contains("marine")) {
                respond(content = "Service Unavailable", status = HttpStatusCode.InternalServerError)
            } else {
                respond(
                    content = forecastJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }

        val adapter = OpenMeteoProviderAdapter(engine = mockEngine)
        val result = adapter.fetchOceanSnapshot(location, nowEpochMs = 1_796_641_200_000L)

        assertTrue(result.isSuccess)
        val snapshot = result.getOrThrow()
        assertTrue(snapshot.isPartial)
        assertNotNull(snapshot.wind)
        assertNotNull(snapshot.weather)
        assertNull(snapshot.wave)
    }
}
