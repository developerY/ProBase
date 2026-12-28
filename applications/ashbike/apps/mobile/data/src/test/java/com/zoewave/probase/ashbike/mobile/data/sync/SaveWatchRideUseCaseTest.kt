package com.zoewave.probase.ashbike.mobile.data.sync

import com.zoewave.ashbike.data.sync.RideSyncPayload
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.RideLocationEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveWatchRideUseCaseTest {

    private val repo = mockk<BikeRideRepo>(relaxed = true)
    private val saveWatchRide = SaveWatchRideUseCase(repo)

    private val ride = BikeRideEntity(
        rideId = "ride-1", startTime = 1, endTime = 2, totalDistance = 3f, averageSpeed = 4f,
        maxSpeed = 5f, elevationGain = 0f, elevationLoss = 0f, caloriesBurned = 6,
        startLat = 1.0, startLng = 2.0, endLat = 3.0, endLng = 4.0
    )
    private val points = listOf(RideLocationEntity(rideId = "ride-1", timestamp = 1, lat = 1.0, lng = 2.0))
    private val text = RideSyncPayload.from(ride, points).encode()

    @Test
    fun `a new ride is saved and can be acknowledged`() = runTest {
        coEvery { repo.getRideById("ride-1") } returns null

        assertEquals("ride-1", saveWatchRide(text))

        coVerify(exactly = 1) { repo.insertRideWithLocations(ride, points) }
    }

    @Test
    fun `a resent ride is acknowledged without overwriting the saved one`() = runTest {
        coEvery { repo.getRideById("ride-1") } returns mockk<BikeRide>()

        assertEquals("ride-1", saveWatchRide(text))

        coVerify(exactly = 0) { repo.insertRideWithLocations(any(), any()) }
    }

    @Test
    fun `an unreadable ride is not acknowledged`() = runTest {
        // What the old release builds sent: field names shortened by R8.
        assertTrue(runCatching { saveWatchRide("""{"a":"ride-1","b":1}""") }.isFailure)

        coVerify(exactly = 0) { repo.insertRideWithLocations(any(), any()) }
    }
}
