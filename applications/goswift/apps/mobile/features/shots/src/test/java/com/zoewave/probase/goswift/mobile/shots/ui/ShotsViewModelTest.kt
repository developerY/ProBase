package com.zoewave.probase.goswift.mobile.shots.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineAdvisoryAiService
import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ShotsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val repository = mockk<ShotRepository>()
    private val advisoryAiService = mockk<CaffeineAdvisoryAiService>()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        coEvery { advisoryAiService.generateTrendAdvisory(any(), any(), any()) } returns AdvisorySummaryResult.DisabledByUser
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty repository emits emptyList without fake doses`() = runTest(testDispatcher) {
        val shotsFlow = MutableStateFlow<List<CaffeineShot>>(emptyList())
        every { repository.getAllShots() } returns shotsFlow
        val viewModel = ShotsViewModel(repository, advisoryAiService)

        // Wait for stateIn to collect
        val job = launch {
            viewModel.uiState.first { it is ShotsUiState.Success }
        }
        advanceUntilIdle()
        
        val state = viewModel.uiState.value
        assertThat(state).isInstanceOf(ShotsUiState.Success::class.java)
        val successState = state as ShotsUiState.Success
        assertThat(successState.shots).isEmpty()
        assertThat(successState.todayGroup).isNull()

        job.cancel()
    }
}
