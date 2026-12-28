package com.zoewave.probase.ashbike.wear.features.home

import com.zoewave.ashbike.model.bike.BikeRideInfo
import com.zoewave.ashbike.model.bike.RideState
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.features.main.service.BikeForegroundService
import com.zoewave.probase.ashbike.features.main.service.BikeServiceManager
import com.zoewave.probase.core.model.location.GpsFix
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WearBikeViewModelTest {

    private lateinit var viewModel: WearBikeViewModel
    private val rideInfo = MutableStateFlow(BikeRideInfo.initial())
    private val serviceManager: BikeServiceManager = mockk(relaxed = true)
    private val settings: AppSettingsRepository = mockk()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { serviceManager.rideInfo } returns rideInfo
        every { settings.unitsFlow } returns flowOf("Imperial")
        viewModel = WearBikeViewModel(serviceManager, settings)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `status follows the ride`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(RideStatus.Idle, viewModel.uiState.value.status)

        val riding = BikeRideInfo.initial().copy(rideState = RideState.Riding, currentTripDistance = 1.5f)
        rideInfo.value = riding
        assertEquals(RideStatus.AcquiringGps, viewModel.uiState.value.status)
        assertEquals(1500f, viewModel.uiState.value.distanceMeters, 0.01f)
        assertEquals(UnitSystem.IMPERIAL, viewModel.uiState.value.units)

        rideInfo.value = riding.copy(ridePath = listOf(mockk<GpsFix>()))
        assertEquals(RideStatus.Riding, viewModel.uiState.value.status)

        rideInfo.value = riding.copy(isPaused = true)
        assertEquals(RideStatus.Paused, viewModel.uiState.value.status)
    }

    @Test
    fun `the centre target starts, pauses and resumes, and never stops a ride`() {
        viewModel.onPrimaryAction(RideStatus.Idle)
        verify { serviceManager.sendCommand(BikeForegroundService.ACTION_START_RIDE) }
        viewModel.onPrimaryAction(RideStatus.Riding)
        viewModel.onPrimaryAction(RideStatus.AcquiringGps)
        verify(exactly = 2) { serviceManager.sendCommand(BikeForegroundService.ACTION_PAUSE_RIDE) }
        viewModel.onPrimaryAction(RideStatus.Paused)
        verify { serviceManager.sendCommand(BikeForegroundService.ACTION_RESUME_RIDE) }
        verify(exactly = 0) { serviceManager.sendCommand(BikeForegroundService.ACTION_STOP_RIDE) }

        viewModel.onStop()
        verify { serviceManager.sendCommand(BikeForegroundService.ACTION_STOP_RIDE) }
    }
}
