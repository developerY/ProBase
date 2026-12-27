package com.zoewave.probase.gotmind.features.tea.audio

import com.zoewave.probase.gotmind.data.audio.AudioEngineType
import com.zoewave.probase.gotmind.data.audio.GotMindAudioCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TeaAudioEngineTest {
    private val testDispatcher = StandardTestDispatcher()
    
    private val coordinator = io.mockk.mockk<GotMindAudioCoordinator>(relaxed = true)
    private lateinit var engine: TeaAudioEngine

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        engine = TeaAudioEngine(coordinator)
    }

    @After
    fun teardown() {
        engine.release()
        Dispatchers.resetMain()
    }

    @Test
    fun `test Zen Tea Audio Engine Unit Tests - kettle start notifies coordinator`() = runTest(testDispatcher) {
        engine.setKettleRunning(true)
        io.mockk.verify { coordinator.notifyTeaEngineStarted() }
    }

    @Test
    fun `test Zen Tea Audio Engine Unit Tests - kettle stop notifies coordinator`() = runTest(testDispatcher) {
        engine.setKettleRunning(true)
        engine.setKettleRunning(false)
        io.mockk.verify { coordinator.notifyEngineStopped(AudioEngineType.TEA) }
    }

    @Test
    fun `engine can still play after a screen releases it`() {
        engine.setKettleRunning(true)
        engine.release()
        assertTrue(engine.canPlay)
        io.mockk.verify { coordinator.notifyEngineStopped(AudioEngineType.TEA) }
    }

    @Test
    fun `test Zen Tea Audio Engine Unit Tests - play chime does not throw`() = runTest(testDispatcher) {
        // Can't run real AudioTrack in JVM, but we can verify it doesn't crash on standard coroutine execution (or catches the error)
        engine.playChime()
        engine.playChime(isCompletion = true)
        // No exceptions means pass
    }
}