package com.zoewave.probase.goswift.mobile.input.ui

import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.units.Volume
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WaterLogViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val records = mutableListOf<HydrationRecord>()
    private val hydrationRepository = mockk<HydrationRepository>()
    private val preferencesRepository = mockk<PreferencesRepository> {
        every { hydrationTargetMl } returns flowOf(2050)
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { hydrationRepository.observeLocalLogCount() } returns flowOf(0)
        coEvery { hydrationRepository.getHydrationRecords(any(), any()) } answers { records.toList() }
        coEvery { hydrationRepository.addHydrationRecord(any(), any()) } answers {
            val liters = firstArg<Double>()
            val time = secondArg<Instant>()
            records += mockk<HydrationRecord> {
                every { volume } returns Volume.liters(liters)
                every { startTime } returns time
            }
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `logging water updates the total against the GoSwift hydration goal`() = runTest(testDispatcher) {
        val viewModel = WaterLogViewModel(hydrationRepository, preferencesRepository)
        val job = launch { viewModel.uiState.collect {} }

        viewModel.logWater(250)
        viewModel.logWater(500)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.totalMl).isEqualTo(750)
        assertThat(viewModel.uiState.value.targetMl).isEqualTo(2050)
        assertThat(viewModel.uiState.value.recentLogs).hasSize(2)
        job.cancel()
    }

    @Test
    fun `out of range amounts are not logged`() = runTest(testDispatcher) {
        val viewModel = WaterLogViewModel(hydrationRepository, preferencesRepository)

        viewModel.logWater(0)
        viewModel.logWater(WaterLogViewModel.MAX_ENTRY_ML + 1)
        advanceUntilIdle()

        coVerify(exactly = 0) { hydrationRepository.addHydrationRecord(any(), any()) }
    }
}
