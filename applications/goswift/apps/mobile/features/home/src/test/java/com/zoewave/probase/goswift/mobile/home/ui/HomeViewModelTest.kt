package com.zoewave.probase.goswift.mobile.home.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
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
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val decayEngine: CaffeineDecayEngine = DeterministicCaffeineDecayEngine()
    private val shotRepository = mockk<ShotRepository>()
    private val preferencesRepository = mockk<PreferencesRepository>()

    private val mockShots = MutableStateFlow<List<CaffeineShot>>(emptyList())

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { shotRepository.getAllShots() } returns mockShots
        coEvery { shotRepository.addShot(any()) } answers {
            val shot = firstArg<CaffeineShot>()
            mockShots.value = mockShots.value + shot
        }
        every { preferencesRepository.dailyLimitMg } returns flowOf(400.0)
        every { preferencesRepository.halfLifeHours } returns flowOf(5.0)
        every { preferencesRepository.sleepThresholdMg } returns flowOf(50.0)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine, shotRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value.remainingMg).isEqualTo(0.0)
    }

    @Test
    fun `logIntake increases remaining caffeine`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine, shotRepository, preferencesRepository)
        
        viewModel.logIntake(100.0)
        
        testDispatcher.scheduler.advanceUntilIdle()

        val currentState = viewModel.uiState.value
        assertThat(abs(currentState.remainingMg - 100.0) < 0.1).isTrue()
    }
}
