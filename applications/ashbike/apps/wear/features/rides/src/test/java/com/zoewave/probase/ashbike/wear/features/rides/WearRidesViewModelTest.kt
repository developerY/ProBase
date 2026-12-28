package com.zoewave.probase.ashbike.wear.features.rides

import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.wear.data.sync.PendingRideSync
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WearRidesViewModelTest {

    private lateinit var viewModel: RidesViewModel
    private val repo: BikeRideRepo = mockk()
    private val pendingRideSync: PendingRideSync = mockk(relaxed = true)
    private val settings: AppSettingsRepository = mockk { every { unitsFlow } returns flowOf("Metric (SI)") }
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        every { repo.getAllRides() } returns flowOf(emptyList())

        viewModel = RidesViewModel(repo, pendingRideSync, settings)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `onEvent OnDeleteClick deletes ride`() = runTest {
        coEvery { repo.deleteById("ride1") } returns Unit

        viewModel.onEvent(RidesEvent.OnDeleteClick("ride1"))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { repo.deleteById("ride1") }
    }

    @Test
    fun `tap to sync resends the ride`() = runTest {
        val ride = mockk<BikeRide> { every { rideId } returns "ride1" }

        viewModel.onEvent(RidesEvent.OnForceSyncClick(ride))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { pendingRideSync.resend("ride1") }
    }

    @Test
    fun `the map gets the ride's points in order`() = runTest {
        val late = LocationPoint(1.0, 1.0, null, timestamp = 2)
        val early = LocationPoint(0.0, 0.0, null, timestamp = 1)
        coEvery { repo.getRideById("ride1") } returns mockk { every { locations } returns listOf(late, early) }
        coEvery { repo.getRideById("gone") } returns null

        assertEquals(RouteUiState.Loaded(listOf(early, late)), viewModel.getRoute("ride1").first())
        assertEquals(RouteUiState.NotFound, viewModel.getRoute("gone").first())
    }
}
