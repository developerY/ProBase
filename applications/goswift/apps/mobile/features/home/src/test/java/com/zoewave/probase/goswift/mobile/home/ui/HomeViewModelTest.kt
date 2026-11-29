package com.zoewave.probase.goswift.mobile.home.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine)
        assertThat(viewModel.uiState.value.remainingMg).isEqualTo(0.0)
    }

    @Test
    fun `logIntake increases remaining caffeine`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine)
        
        viewModel.logIntake(100.0)
        
        testDispatcher.scheduler.advanceUntilIdle()

        val currentState = viewModel.uiState.value
        // Use tolerance for floating point calculations due to tiny instant delays
        assertThat(abs(currentState.remainingMg - 100.0) < 0.1).isTrue()
    }
}
