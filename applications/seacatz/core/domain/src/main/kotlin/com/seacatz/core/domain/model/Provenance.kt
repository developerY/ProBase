package com.seacatz.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DataKind(val badgeLabel: String, val displayName: String) {
    OBSERVATION("OBS", "Observed (Station / Buoy)"),
    FORECAST("FCST", "Forecast (Time Series)"),
    MODEL_ESTIMATE("MODEL", "Modeled (Grid Estimate)"),
    USER_REPORTED("REPORT", "User Reported"),
}

@Serializable
enum class QualityStatus(val label: String) {
    FRESH("Fresh"),
    MISSING("Missing"),
    STALE("Stale"),
    INVALID("Invalid"),
    FUTURE_DATED("Future-dated"),
    CONFLICTING("Conflicting"),
    LOW_RESOLUTION("Low resolution"),
}

/**
 * Full provenance record attached to every ocean and weather reading.
 * All timestamps are stored as UTC epoch milliseconds and formatted in the location's IANA timezone at display time.
 */
@Serializable
data class DataProvenance(
    val providerName: String,
    val modelOrStation: String,
    val dataKind: DataKind,
    val issuedAtEpochMs: Long,
    val validAtEpochMs: Long,
    val retrievedAtEpochMs: Long,
    val gridOrStationLat: Double? = null,
    val gridOrStationLon: Double? = null,
    val distanceKm: Double? = null,
    val spatialResolution: String? = null,
    val qualityStatus: QualityStatus = QualityStatus.FRESH,
    val caveats: List<String> = emptyList(),
) {
    fun ageMinutes(nowEpochMs: Long): Long {
        val diff = nowEpochMs - validAtEpochMs
        return if (diff < 0) 0L else diff / 60_000L
    }

    fun formatCompactAge(nowEpochMs: Long): String {
        val minutes = ageMinutes(nowEpochMs)
        return when {
            minutes < 1 -> "Now"
            minutes < 60 -> "${minutes}m"
            minutes < 24 * 60 -> "${minutes / 60}h"
            else -> "${minutes / (24 * 60)}d"
        }
    }
}
