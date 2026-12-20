package com.zoewave.probase.gotmind.features.learn.ui

import com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
import com.zoewave.probase.gotmind.data.repository.LearnPreferencesRepository
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioController
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LearnViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val prefsFlow = MutableStateFlow(LearnUserLearningState())
    private val mockStore = mockk<LearnPreferencesRepository>(relaxed = true) {
        io.mockk.every { userStateFlow } returns prefsFlow
    }
    private val mockAudio = mockk<LearnAmbientAudioController>(relaxed = true)
    private val mockAnalytics = mockk<FirebaseAnalyticsHelper>(relaxed = true)

    private lateinit var viewModel: LearnViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LearnViewModel(mockStore, mockAudio, mockAnalytics)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test Learn ViewModel Unit Tests - initial state`() = runTest(testDispatcher) {
        val state = viewModel.userState.value
        assertNotNull(state)
        assertEquals(22 + state.completedLessonIds.size, state.totalCompletedCount)
    }

    @Test
    fun `test Learn ViewModel Unit Tests - mark lesson completed logs analytics`() = runTest(testDispatcher) {
        viewModel.markLessonCompleted("ocean_tides")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { mockStore.markLessonCompleted("ocean_tides") }
        verify { mockAnalytics.logEvent(com.zoewave.probase.gotmind.analytics.AnalyticsEvent(type = "learn_lesson_complete")) }
    }

    @Test
    fun `test Learn ViewModel Unit Tests - toggle bookmark and saved word`() = runTest(testDispatcher) {
        viewModel.toggleBookmark("ocean_tides")
        viewModel.toggleSavedWord("petrichor")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { mockStore.toggleBookmark("ocean_tides") }
        coVerify { mockStore.toggleSavedWord("petrichor") }
    }

    @Test
    fun `test Learn ViewModel Unit Tests - toggle soundscape and onCleared cleanup`() = runTest(testDispatcher) {
        val soundscape = LearnSoundscape("ocean_waves", "Ocean Waves", "Surf", "5 min", 100.0, 0.2)
        viewModel.toggleSoundscape(soundscape)
        assertTrue(viewModel.isPlayingSound.value)
        verify { mockAudio.play(soundscape, any()) }

        viewModel.stopSoundscape()
        verify { mockAudio.stop() }
    }
}
