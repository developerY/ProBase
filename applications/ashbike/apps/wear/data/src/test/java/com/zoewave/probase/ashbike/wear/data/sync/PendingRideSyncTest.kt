package com.zoewave.probase.ashbike.wear.data.sync

import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.RideLocationEntity
import com.zoewave.probase.ashbike.database.RideWithLocations
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PendingRideSyncTest {

    private val repo = mockk<BikeRideRepo>()
    private val engine = mockk<RideSyncEngine>(relaxed = true)
    private val pending = PendingRideSync(repo, engine)

    private fun summary(id: String, acknowledged: Boolean) = mockk<BikeRide> {
        every { rideId } returns id
        every { isAcknowledged } returns acknowledged
    }

    @Test
    fun `only rides the phone has not confirmed are resent, with points in order`() = runTest {
        val entity = mockk<BikeRideEntity>()
        val first = RideLocationEntity(id = 2, rideId = "new", timestamp = 1, lat = 0.0, lng = 0.0)
        val second = RideLocationEntity(id = 1, rideId = "new", timestamp = 2, lat = 0.0, lng = 0.0)
        every { repo.getAllRides() } returns flowOf(listOf(summary("old", true), summary("new", false)))
        every { repo.getRideWithLocations("new") } returns flowOf(RideWithLocations(entity, listOf(second, first)))

        pending.resendAll()

        coVerify(exactly = 1) { engine.syncCompletedRide(any(), any()) }
        coVerify { engine.syncCompletedRide(entity, listOf(first, second)) }
    }

    @Test
    fun `a ride deleted meanwhile is skipped`() = runTest {
        every { repo.getRideWithLocations("gone") } returns flowOf(null)

        pending.resend("gone")

        coVerify(exactly = 0) { engine.syncCompletedRide(any(), any()) }
    }
}
