package com.zoewave.probase.ashbike.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import java.util.UUID

@Entity(tableName = "bike_rides_table")
data class BikeRideEntity(
    @PrimaryKey val rideId: String = UUID.randomUUID().toString(),

    // Core BikeRide Information
    val startTime: Long,
    val endTime: Long,
    val totalDistance: Float,
    val averageSpeed: Float,
    val maxSpeed: Float,

    // Elevation and Fitness Data
    val elevationGain: Float,
    val elevationLoss: Float,
    val caloriesBurned: Int,

    // Optional Health Connect
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val healthConnectRecordId: String? = null, // We are using the rideId for this
    val isHealthDataSynced: Boolean = false,

    // Environmental & Context
    val weatherCondition: String? = null,
    val rideType: String? = null,

    // User Feedback
    val notes: String? = null,
    val rating: Int? = null,
    @ColumnInfo(name = "is_synced_to_health_connect")
    val isSynced: Boolean = false,
    @ColumnInfo(name = "is_acknowledged")
    var isAcknowledged: Boolean = false,

    // Bike & Battery
    val bikeId: String? = null,
    val batteryStart: Int? = null,
    val batteryEnd: Int? = null,

    // Start/End coords for quick queries (route itself lives in child table)
    val startLat: Double,
    val startLng: Double,
    val endLat: Double,
    val endLng: Double
) {
    companion object {
        /** [endTime] of a ride that is still being recorded. List queries hide these rows. */
        const val IN_PROGRESS = 0L
    }
}
