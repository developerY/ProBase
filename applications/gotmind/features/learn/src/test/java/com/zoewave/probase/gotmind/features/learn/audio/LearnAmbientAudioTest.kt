package com.zoewave.probase.gotmind.features.learn.audio

import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LearnAmbientAudioTest {

    private val testDispatcher = StandardTestDispatcher()
    private val coordinator = mockk<GotMindAudioCoordinator>(relaxed = true)
    private lateinit var player: LearnAmbientAudioPlayer

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        player = LearnAmbientAudioPlayer(coordinator)
    }

    @After
    fun teardown() {
        player.stop()
        Dispatchers.resetMain()
    }

    @Test
    fun `test Learn Ambient Audio Unit Tests - play notifies coordinator`() = runTest(testDispatcher) {
        val soundscape = LearnSoundscape(
            id = "test",
            title = "Test",
            subtitle = "Sub",
            durationLabel = "5 min",
            baseFrequencyHz = 220.0,
            modulationHz = 0.5
        )
        player.play(soundscape, this)
        verify { coordinator.notifyZenEngineStarted() }
    }

    @Test
    fun `test Learn Ambient Audio Unit Tests - stop handles state cleanly`() = runTest(testDispatcher) {
        player.stop()
        // Ensure no exception thrown
    }
}
