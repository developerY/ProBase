package com.zoewave.probase.gotmind.features.tea.ui

import com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
import com.zoewave.probase.gotmind.data.repository.TeaPreferencesRepository
import com.zoewave.probase.gotmind.data.repository.ZenSessionHistoryRepository
import com.zoewave.probase.gotmind.features.tea.audio.TeaAudioController
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.zoewave.probase.gotmind.data.repository.TeaPreferences

@OptIn(ExperimentalCoroutinesApi::class)
class TeaViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val prefsFlow = MutableStateFlow(TeaPreferences())
    private val mockPrefs = mockk<TeaPreferencesRepository>(relaxed = true) {
        io.mockk.every { preferences } returns prefsFlow
    }
    private val mockHistory = mockk<ZenSessionHistoryRepository>(relaxed = true)
    private val mockAudio = mockk<TeaAudioController>(relaxed = true)
    private val mockAnalytics = mockk<FirebaseAnalyticsHelper>(relaxed = true)

    private lateinit var viewModel: TeaViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TeaViewModel(mockPrefs, mockHistory, mockAudio, mockAnalytics)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test Zen Tea ViewModel Unit Tests - initial state`() = runTest(testDispatcher) {
        val state = viewModel.uiState.value
        assertEquals(0, state.selectedStageIndex)
        assertNotNull(state.stages)
        assertNotNull(state.seasons)
    }

    @Test
    fun `kettle starts off and the button matches the sound`() = runTest(testDispatcher) {
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isKettlePlaying)

        viewModel.toggleKettleSound()
        assertTrue(viewModel.uiState.value.isKettlePlaying)
        verify { mockAudio.setKettleRunning(true) }

        viewModel.toggleKettleSound()
        assertFalse(viewModel.uiState.value.isKettlePlaying)
        verify { mockAudio.setKettleRunning(false) }
    }

    @Test
    fun `test Zen Tea ViewModel Unit Tests - select season and start session`() = runTest(testDispatcher) {
        viewModel.selectSeason("summer")
        assertEquals("summer", viewModel.uiState.value.selectedSeasonId)

        viewModel.startSession("summer")
        assertEquals("summer", viewModel.uiState.value.activeSessionSeasonId)
        assertEquals(0, viewModel.uiState.value.sessionStepIndex)
        verify { mockAnalytics.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "tea_session_start")) }
    }

    @Test
    fun `test Zen Tea ViewModel Unit Tests - complete session logs to history`() = runTest(testDispatcher) {
        viewModel.startSession("summer")

        // Fast forward through all stages
        val numStages = viewModel.uiState.value.stages.size
        for (i in 0 until numStages) {
            viewModel.nextSessionStep()
        }

        assertEquals(numStages, viewModel.uiState.value.sessionStepIndex)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { mockHistory.recordSession(any(), "Zen Tea", any()) }
        coVerify { mockPrefs.incrementCompletedRituals() }
        verify { mockAnalytics.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "tea_session_complete")) }
    }
}