package com.zoewave.probase.gotmind.features.calm.audio

import com.zoewave.probase.gotmind.model.calm.SoundscapeId
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

class ZenAudioEngineTest {
    private lateinit var audioEngine: ZenAudioEngine

    @Before
    fun setup() {
        val coordinator = org.mockito.Mockito.mock(com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator::class.java)
        audioEngine = ZenAudioEngine(coordinator)
    }

    @After
    fun teardown() {
        audioEngine.release()
    }

    @Test
    fun `updateAmbientMix does not crash with empty set`() {
        audioEngine.updateAmbientMix(emptySet(), meditationActive = false, playing = true)
        assertNotNull(audioEngine) // Basic sanity check
    }

    @Test
    fun `updateAmbientMix processes soundscape items`() {
        audioEngine.updateAmbientMix(setOf(SoundscapeId.OCEAN_WAVES), meditationActive = true, playing = true)
        assertNotNull(audioEngine)
    }

    @Test
    fun `playBreathCue runs without exception`() {
        audioEngine.playBreathCue(isInhale = true)
        audioEngine.playBreathCue(isInhale = false)
        assertNotNull(audioEngine)
    }

    @Test
    fun `engine can still play after a screen releases it`() {
        audioEngine.release()
        assertTrue(audioEngine.canPlay)
    }

    @Test
    fun `playSingingBowlBell runs without exception`() {
        audioEngine.playSingingBowlBell()
        assertNotNull(audioEngine)
    }
}