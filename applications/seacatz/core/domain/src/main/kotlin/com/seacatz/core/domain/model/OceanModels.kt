package com.seacatz.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class LocationType(val displayName: String) {
    VERIFIED_LAUNCH("Verified launch"),
    SANDY_BEACH("Sandy beach"),
    BAY_DUNE_LAUNCH("Bay & dune launch"),
    SURF_BREAK("Surf break"),
    MARINA_PORT("Marina / port"),
    USER_PIN("User-saved pin"),
}

@Serializable
data class CoastalLocation(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val locationType: LocationType,
    val isVerified: Boolean,
    val isFavorite: Boolean = false,
    val supportedActivities: List<ActivityType> = ActivityType.entries,
    val accessNotes: String = "",
    val localHazards: List<String> = emptyList(),
    val userNotes: String = "",
    val stationDistanceKm: Double? = null,
    val gridResolutionLabel: String? = null,
)

@Serializable
data class WindReading(
    val sustainedSpeedMs: Double?,
    val gustSpeedMs: Double?,
    val directionDegrees: Double?,
    val directionConvention: DirectionConvention = DirectionConvention.FROM,
    val measurementHeightMeters: Double = 10.0,
    val provenance: DataProvenance,
)

@Serializable
data class SwellComponent(
    val heightMeters: Double,
    val periodSeconds: Double,
    val directionDegreesFrom: Double,
)

@Serializable
data class WaveReading(
    val significantHeightMeters: Double?,
    val dominantPeriodSeconds: Double?,
    val meanDirectionDegreesFrom: Double?,
    val primarySwell: SwellComponent? = null,
    val windWave: SwellComponent? = null,
    val isOffshoreGridModel: Boolean = true,
    val provenance: DataProvenance,
)

@Serializable
enum class TidePhase(val label: String) {
    RISING("Rising"),
    FALLING("Falling"),
    HIGH("High"),
    LOW("Low"),
    UNKNOWN("Unknown"),
}

@Serializable
data class TideExtreme(
    val isHigh: Boolean,
    val timeEpochMs: Long,
    val heightMeters: Double,
)

@Serializable
data class TidalReading(
    val waterLevelMeters: Double?,
    val verticalDatum: String?,
    val phase: TidePhase = TidePhase.UNKNOWN,
    val nextHigh: TideExtreme? = null,
    val nextLow: TideExtreme? = null,
    val tidalRangeMeters: Double? = null,
    val stationName: String? = null,
    val provenance: DataProvenance,
)

@Serializable
enum class WaterQualityStatus(val label: String) {
    NO_READING("No reading"),
    ADVISORY_ACTIVE("Advisory active"),
    EXCELLENT("Excellent (Authoritative)"),
    GOOD("Good (Authoritative)"),
    SUFFICIENT("Sufficient (Authoritative)"),
    POOR("Poor (Authoritative)"),
}

@Serializable
data class WaterReading(
    val seaSurfaceTempC: Double?,
    val tempDepthNote: String = "Surface temp (SST)",
    val visibilityMeters: Double? = null,
    val visibilitySource: String? = null,
    val waterQualityStatus: WaterQualityStatus = WaterQualityStatus.NO_READING,
    val waterQualitySampleDate: String? = null,
    val waterQualityAuthority: String? = null,
    val waterQualityNote: String? = null,
    val provenance: DataProvenance,
)

@Serializable
enum class WarningSeverity(val badgeLabel: String) {
    YELLOW("YELLOW"),
    AMBER("AMBER"),
    RED("RED"),
    ADVISORY("ADVISORY"),
}

@Serializable
data class MarineWarning(
    val id: String,
    val title: String,
    val issuer: String,
    val severity: WarningSeverity,
    val affectedArea: String,
    val summary: String,
    val issuedAtEpochMs: Long,
    val validUntilEpochMs: Long,
    val sourceUrl: String,
)

@Serializable
data class MarineReading(
    val currentSpeedMs: Double?,
    val currentDirectionDegrees: Double?,
    val currentDirectionConvention: DirectionConvention = DirectionConvention.TOWARD,
    val isModeledCurrent: Boolean = true,
    val seaStateSummary: String? = null,
    val warnings: List<MarineWarning> = emptyList(),
    val warningFeedAvailable: Boolean = true,
    val warningFeedIssuer: String? = null,
    val provenance: DataProvenance,
)

@Serializable
data class WeatherReading(
    val airTempC: Double?,
    val apparentTempC: Double? = null,
    val uvIndex: Double? = null,
    val precipitationMmPerHour: Double? = null,
    val precipitationProbabilityPercent: Int? = null,
    val skyCondition: String? = null,
    val stormRiskFlag: Boolean = false,
    val provenance: DataProvenance,
)

@Serializable
data class ForecastPoint(
    val validAtEpochMs: Long,
    val windSpeedMs: Double?,
    val windGustMs: Double?,
    val windDirectionFromDeg: Double?,
    val waveHeightMeters: Double?,
    val wavePeriodSeconds: Double?,
    val waveDirectionFromDeg: Double?,
    val tideHeightMeters: Double?,
    val tidePhase: TidePhase = TidePhase.UNKNOWN,
    val airTempC: Double? = null,
    val precipitationProbabilityPercent: Int? = null,
)

@Serializable
data class OceanSnapshot(
    val location: CoastalLocation,
    val retrievedAtEpochMs: Long,
    val isCachedOffline: Boolean = false,
    val isSampleData: Boolean = false,
    val isPartial: Boolean = false,
    val wind: WindReading?,
    val wave: WaveReading?,
    val tidal: TidalReading?,
    val water: WaterReading?,
    val marine: MarineReading?,
    val weather: WeatherReading?,
    val hourlyForecast: List<ForecastPoint> = emptyList(),
    val forecastIssuedAtEpochMs: Long = retrievedAtEpochMs,
    val forecastProvider: String = "Open-Meteo Marine & Forecast",
)
