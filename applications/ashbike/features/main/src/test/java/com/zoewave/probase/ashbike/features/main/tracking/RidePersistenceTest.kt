package com.zoewave.probase.ashbike.features.main.tracking

import com.google.common.truth.Truth.assertThat
import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.RideLocationEntity
import com.zoewave.probase.ashbike.database.RideWithLocations
import com.zoewave.probase.ashbike.features.main.usecase.RecoverInterruptedRidesUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class RidePersistenceTest {

    private val savedRides = mutableListOf<BikeRideEntity>()
    private val savedPoints = mutableListOf<RideLocationEntity>()
    private val repo = mockk<BikeRideRepo>(relaxed = true) {
        coEvery { saveRideProgress(capture(savedRides), any()) } answers { savedPoints += secondArg<List<RideLocationEntity>>() }
    }
    private val syncEngine = mockk<RideSyncEngine>(relaxed = true)

    @Test
    fun `each point is saved once and only finish completes the ride`() = runTest {
        val recorder = RideRecorder(repo)
        recorder.addPoint(point(1_000))
        recorder.checkpoint(ride)
        recorder.addPoint(point(2_000))
        recorder.finish(ride)
        recorder.checkpoint(ride) // A late checkpoint must not reopen the ride

        assertThat(savedPoints.map { it.timestamp }).containsExactly(1_000L, 2_000L).inOrder()
        assertThat(savedRides.map { it.endTime }).containsExactly(BikeRideEntity.IN_PROGRESS, 9_000L).inOrder()
    }

    @Test
    fun `points from a failed save are retried`() = runTest {
        val failing = mockk<BikeRideRepo> { coEvery { saveRideProgress(any(), any()) } throws IOException("disk full") andThen Unit }
        val recorder = RideRecorder(failing)
        recorder.addPoint(point(1_000))

        assertThat(runCatching { recorder.checkpoint(ride) }.isFailure).isTrue()
        assertThat(recorder.pendingCount).isEqualTo(1)
        recorder.checkpoint(ride)
        assertThat(recorder.pendingCount).isEqualTo(0)
    }

    @Test
    fun `interrupted ride is finalized from its last saved point and synced`() = runTest {
        val interrupted = ride.copy(endTime = BikeRideEntity.IN_PROGRESS, startTime = 0, totalDistance = 100f, averageSpeed = 36f)
        coEvery { repo.getInterruptedRides(50_000) } returns
            listOf(RideWithLocations(interrupted, listOf(point(20_000, id = 8), point(10_000, id = 7))))

        RecoverInterruptedRidesUseCase(repo, syncEngine)(startedBefore = 50_000)

        val recovered = savedRides.single()
        assertThat(recovered.endTime).isEqualTo(20_000)
        assertThat(recovered.averageSpeed).isEqualTo(36f) // 10 s riding, 10 s paused
        coVerify { syncEngine.syncCompletedRide(recovered, match { p -> p.size == 2 && p.all { it.id == 0L } }) }
    }

    @Test
    fun `interrupted ride without any points is removed`() = runTest {
        coEvery { repo.getInterruptedRides(any()) } returns listOf(RideWithLocations(ride, emptyList()))

        RecoverInterruptedRidesUseCase(repo, syncEngine)(startedBefore = 50_000)

        coVerify { repo.deleteById("ride") }
        assertThat(savedRides).isEmpty()
    }

    private fun point(time: Long, id: Long = 0) =
        RideLocationEntity(id = id, rideId = "ride", timestamp = time, lat = 40.0, lng = -73.0)

    private val ride = BikeRideEntity(
        rideId = "ride", startTime = 500, endTime = 9_000, totalDistance = 10f, averageSpeed = 1f,
        maxSpeed = 2f, elevationGain = 0f, elevationLoss = 0f, caloriesBurned = 0,
        startLat = 0.0, startLng = 0.0, endLat = 0.0, endLng = 0.0
    )
}
