package com.zoewave.probase.ashbike.wear.features.home

import com.zoewave.ashbike.model.bike.UnitSystem

/** Everything here is metric; [units] decides how the screen shows it. */
data class WearBikeUiState(
    val speedKmh: Float = 0f,
    val distanceMeters: Float = 0f,
    val duration: String = "00:00",
    val heartRate: Int = 0,
    val calories: Int = 0,
    val status: RideStatus = RideStatus.Idle,
    val units: UnitSystem = UnitSystem.METRIC
)

enum class RideStatus {
    Idle,
    /** Recording, but no usable GPS point has arrived yet. */
    AcquiringGps,
    Riding,
    Paused
}
