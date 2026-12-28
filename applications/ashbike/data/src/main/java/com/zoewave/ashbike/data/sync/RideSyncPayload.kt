package com.zoewave.ashbike.data.sync

import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.RideLocationEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where a ride travels in the Wearable Data Layer. Must match the paths in both manifests. */
object RideSyncProtocol {
    const val RIDE_PATH = "/completed_ride/"
    const val ACK_PATH = "/sync_ack/"
    const val KEY_PAYLOAD = "payload"
    const val KEY_TIMESTAMP = "timestamp"
}

/**
 * A finished ride as sent from the watch to the phone.
 *
 * The two apps are built, minified and updated separately, so every name here is part of a wire
 * format: do not rename a [SerialName], and give new fields a default. Raise [VERSION] only for a
 * change that an older phone app would misread.
 *
 * Local state (row ids, Health Connect and acknowledgement flags) is deliberately not sent.
 */
@Serializable
data class RideSyncPayload(
    @SerialName("version") val version: Int,
    @SerialName("rideId") val rideId: String,
    @SerialName("startTime") val startTime: Long,
    @SerialName("endTime") val endTime: Long,
    @SerialName("totalDistance") val totalDistance: Float,
    @SerialName("averageSpeed") val averageSpeed: Float,
    @SerialName("maxSpeed") val maxSpeed: Float,
    @SerialName("elevationGain") val elevationGain: Float,
    @SerialName("elevationLoss") val elevationLoss: Float,
    @SerialName("caloriesBurned") val caloriesBurned: Int,
    @SerialName("avgHeartRate") val avgHeartRate: Int? = null,
    @SerialName("maxHeartRate") val maxHeartRate: Int? = null,
    @SerialName("weatherCondition") val weatherCondition: String? = null,
    @SerialName("rideType") val rideType: String? = null,
    @SerialName("notes") val notes: String? = null,
    @SerialName("rating") val rating: Int? = null,
    @SerialName("bikeId") val bikeId: String? = null,
    @SerialName("batteryStart") val batteryStart: Int? = null,
    @SerialName("batteryEnd") val batteryEnd: Int? = null,
    @SerialName("startLat") val startLat: Double,
    @SerialName("startLng") val startLng: Double,
    @SerialName("endLat") val endLat: Double,
    @SerialName("endLng") val endLng: Double,
    @SerialName("points") val points: List<Point>
) {
    @Serializable
    data class Point(
        @SerialName("t") val timestamp: Long,
        @SerialName("lat") val lat: Double,
        @SerialName("lng") val lng: Double,
        @SerialName("ele") val elevation: Float? = null
    )

    fun encode(): String = json.encodeToString(serializer(), this)

    fun toRide() = BikeRideEntity(
        rideId = rideId,
        startTime = startTime,
        endTime = endTime,
        totalDistance = totalDistance,
        averageSpeed = averageSpeed,
        maxSpeed = maxSpeed,
        elevationGain = elevationGain,
        elevationLoss = elevationLoss,
        caloriesBurned = caloriesBurned,
        avgHeartRate = avgHeartRate,
        maxHeartRate = maxHeartRate,
        weatherCondition = weatherCondition,
        rideType = rideType,
        notes = notes,
        rating = rating,
        bikeId = bikeId,
        batteryStart = batteryStart,
        batteryEnd = batteryEnd,
        startLat = startLat,
        startLng = startLng,
        endLat = endLat,
        endLng = endLng
    )

    /** Row ids are left at 0 so the receiving database assigns its own. */
    fun toLocations() = points.map {
        RideLocationEntity(
            rideId = rideId,
            timestamp = it.timestamp,
            lat = it.lat,
            lng = it.lng,
            elevation = it.elevation
        )
    }

    companion object {
        const val VERSION = 1

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            allowSpecialFloatingPointValues = true
        }

        /** @throws IllegalArgumentException if the text is malformed or from an unsupported version. */
        fun decode(text: String): RideSyncPayload {
            val payload = json.decodeFromString(serializer(), text)
            require(payload.version <= VERSION) { "Unsupported ride payload version ${payload.version}" }
            return payload
        }

        fun from(ride: BikeRideEntity, locations: List<RideLocationEntity>) = RideSyncPayload(
            version = VERSION,
            rideId = ride.rideId,
            startTime = ride.startTime,
            endTime = ride.endTime,
            totalDistance = ride.totalDistance,
            averageSpeed = ride.averageSpeed,
            maxSpeed = ride.maxSpeed,
            elevationGain = ride.elevationGain,
            elevationLoss = ride.elevationLoss,
            caloriesBurned = ride.caloriesBurned,
            avgHeartRate = ride.avgHeartRate,
            maxHeartRate = ride.maxHeartRate,
            weatherCondition = ride.weatherCondition,
            rideType = ride.rideType,
            notes = ride.notes,
            rating = ride.rating,
            bikeId = ride.bikeId,
            batteryStart = ride.batteryStart,
            batteryEnd = ride.batteryEnd,
            startLat = ride.startLat,
            startLng = ride.startLng,
            endLat = ride.endLat,
            endLng = ride.endLng,
            points = locations.map { Point(it.timestamp, it.lat, it.lng, it.elevation) }
        )
    }
}
