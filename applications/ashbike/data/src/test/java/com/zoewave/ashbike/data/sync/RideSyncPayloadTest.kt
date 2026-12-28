package com.zoewave.ashbike.data.sync

import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.RideLocationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RideSyncPayloadTest {

    private val ride = BikeRideEntity(
        rideId = "ride-1", startTime = 1_000, endTime = 61_000, totalDistance = 512.5f,
        averageSpeed = 18.5f, maxSpeed = 31f, elevationGain = 12f, elevationLoss = 8f,
        caloriesBurned = 42, avgHeartRate = 131, maxHeartRate = 160, notes = "Windy",
        startLat = 40.1, startLng = -73.1, endLat = 40.2, endLng = -73.2
    )
    private val points = listOf(
        RideLocationEntity(id = 7, rideId = "ride-1", timestamp = 1_000, lat = 40.1, lng = -73.1, elevation = 10f),
        RideLocationEntity(id = 8, rideId = "ride-1", timestamp = 2_000, lat = 40.2, lng = -73.2)
    )

    @Test
    fun `a ride survives the trip, except for local row ids`() {
        val received = RideSyncPayload.decode(RideSyncPayload.from(ride, points).encode())

        assertEquals(ride, received.toRide())
        assertEquals(points.map { it.copy(id = 0) }, received.toLocations())
    }

    @Test
    fun `local sync state is not sent`() {
        val local = ride.copy(isAcknowledged = true, isHealthDataSynced = true, healthConnectRecordId = "hc")

        assertEquals(ride, RideSyncPayload.decode(RideSyncPayload.from(local, points).encode()).toRide())
    }

    /** Released apps depend on these exact names. If this fails, the wire format changed. */
    @Test
    fun `reads the version 1 wire format`() {
        val text = """{"version":1,"rideId":"ride-1","startTime":1000,"endTime":61000,
            "totalDistance":512.5,"averageSpeed":18.5,"maxSpeed":31.0,"elevationGain":12.0,
            "elevationLoss":8.0,"caloriesBurned":42,"avgHeartRate":131,"maxHeartRate":160,
            "notes":"Windy","startLat":40.1,"startLng":-73.1,"endLat":40.2,"endLng":-73.2,
            "points":[{"t":1000,"lat":40.1,"lng":-73.1,"ele":10.0},{"t":2000,"lat":40.2,"lng":-73.2}],
            "addedLater":true}"""

        val payload = RideSyncPayload.decode(text)

        assertEquals(ride, payload.toRide())
        assertEquals(points.map { it.copy(id = 0) }, payload.toLocations())
    }

    @Test
    fun `non-finite numbers do not break sync`() {
        val odd = ride.copy(averageSpeed = Float.NaN)

        assertEquals(Float.NaN, RideSyncPayload.decode(RideSyncPayload.from(odd, points).encode()).averageSpeed)
    }

    @Test
    fun `a newer version is refused rather than misread`() {
        val newer = RideSyncPayload.from(ride, points).copy(version = RideSyncPayload.VERSION + 1).encode()

        assertThrows(IllegalArgumentException::class.java) { RideSyncPayload.decode(newer) }
    }
}
