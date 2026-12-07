package com.seacatz.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Isolated network DTOs for Open-Meteo Atmospheric Forecast API.
 * Never exposed outside :core:network.
 */
@Serializable
data class OpenMeteoForecastDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "UTC",
    val current: OpenMeteoCurrentWeatherDto? = null,
    val hourly: OpenMeteoHourlyWeatherDto? = null,
)

@Serializable
data class OpenMeteoCurrentWeatherDto(
    val time: String? = null,
    @SerialName("temperature_2m") val temperature2m: Double? = null,
    @SerialName("apparent_temperature") val apparentTemperature: Double? = null,
    @SerialName("wind_speed_10m") val windSpeed10mMs: Double? = null,
    @SerialName("wind_gusts_10m") val windGusts10mMs: Double? = null,
    @SerialName("wind_direction_10m") val windDirection10mDeg: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    val precipitation: Double? = null,
)

@Serializable
data class OpenMeteoHourlyWeatherDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m") val windSpeed10mMs: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m") val windGusts10mMs: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m") val windDirection10mDeg: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
)

/**
 * Isolated network DTOs for Open-Meteo Marine Weather API.
 */
@Serializable
data class OpenMeteoMarineDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "UTC",
    val current: OpenMeteoCurrentMarineDto? = null,
    val hourly: OpenMeteoHourlyMarineDto? = null,
)

@Serializable
data class OpenMeteoCurrentMarineDto(
    val time: String? = null,
    @SerialName("wave_height") val waveHeightM: Double? = null,
    @SerialName("wave_period") val wavePeriodS: Double? = null,
    @SerialName("wave_direction") val waveDirectionFromDeg: Double? = null,
    @SerialName("swell_wave_height") val swellWaveHeightM: Double? = null,
    @SerialName("swell_wave_period") val swellWavePeriodS: Double? = null,
    @SerialName("swell_wave_direction") val swellWaveDirectionFromDeg: Double? = null,
    @SerialName("wind_wave_height") val windWaveHeightM: Double? = null,
    @SerialName("wind_wave_period") val windWavePeriodS: Double? = null,
    @SerialName("wind_wave_direction") val windWaveDirectionFromDeg: Double? = null,
    @SerialName("sea_surface_temperature") val seaSurfaceTempC: Double? = null,
    @SerialName("ocean_current_velocity") val oceanCurrentVelocityMs: Double? = null,
    @SerialName("ocean_current_direction") val oceanCurrentDirectionDeg: Double? = null,
    @SerialName("sea_level_height_msl") val seaLevelHeightMslM: Double? = null,
)

@Serializable
data class OpenMeteoHourlyMarineDto(
    val time: List<String> = emptyList(),
    @SerialName("wave_height") val waveHeightM: List<Double?> = emptyList(),
    @SerialName("wave_period") val wavePeriodS: List<Double?> = emptyList(),
    @SerialName("wave_direction") val waveDirectionFromDeg: List<Double?> = emptyList(),
    @SerialName("sea_level_height_msl") val seaLevelHeightMslM: List<Double?> = emptyList(),
)
