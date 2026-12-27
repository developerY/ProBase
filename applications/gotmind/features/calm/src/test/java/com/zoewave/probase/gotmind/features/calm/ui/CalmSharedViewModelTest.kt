package com.zoewave.probase.gotmind.features.calm.ui

import com.zoewave.probase.gotmind.data.repository.AppSettingsRepository
import com.zoewave.probase.gotmind.database.dao.CalmDao
import com.zoewave.probase.gotmind.features.calm.audio.ZenAudioEngine
import com.zoewave.probase.gotmind.features.calm.data.CalmRepository
import com.zoewave.probase.gotmind.model.calm.BreathingTechniqueId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import com.zoewave.probase.gotmind.database.SessionRecordEntity
import com.zoewave.probase.gotmind.database.FavoriteExerciseEntity
import com.zoewave.probase.gotmind.database.SavedSoundMixEntity
import com.zoewave.probase.gotmind.model.ZenStats

@OptIn(ExperimentalCoroutinesApi::class)
class CalmSharedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: CalmSharedViewModel
    private lateinit var mockRepository: CalmRepository
    private lateinit var mockAppSettingsRepo: AppSettingsRepository
    private lateinit var mockCalmDao: CalmDao
    private lateinit var mockAudioEngine: ZenAudioEngine

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        mockAppSettingsRepo = mock(AppSettingsRepository::class.java)
        `when`(mockAppSettingsRepo.zenStatsFlow).thenReturn(flowOf(ZenStats(0, 0, 0L)))
        `when`(mockAppSettingsRepo.quietStartingBellFlow).thenReturn(flowOf(true))
        `when`(mockAppSettingsRepo.quietEndingBellFlow).thenReturn(flowOf(true))
        `when`(mockAppSettingsRepo.quietBackgroundSoundFlow).thenReturn(flowOf("None"))
        `when`(mockAppSettingsRepo.quietSilentModeFlow).thenReturn(flowOf(false))
        `when`(mockAppSettingsRepo.quietScreenDimmingFlow).thenReturn(flowOf(false))
        `when`(mockAppSettingsRepo.weeklyGoalTargetFlow).thenReturn(flowOf(3))
        `when`(mockAppSettingsRepo.breathingAudioEnabledFlow).thenReturn(flowOf(true))

        mockCalmDao = mock(CalmDao::class.java)
        `when`(mockCalmDao.getAllSavedMixes()).thenReturn(flowOf(emptyList()))
        `when`(mockCalmDao.getAllFavorites()).thenReturn(flowOf(emptyList()))
        `when`(mockCalmDao.getAllSessions()).thenReturn(flowOf(emptyList()))

        mockRepository = CalmRepository(mockAppSettingsRepo, mockCalmDao)
        mockAudioEngine = mock(ZenAudioEngine::class.java)

        viewModel = CalmSharedViewModel(mockRepository, mockAudioEngine)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial states are correctly set`() = runTest {
        val breathingState = viewModel.breathingState.value
        assertEquals(BreathingTechniqueId.RELAXING, breathingState.technique)
        assertFalse(breathingState.isRunning)

        val meditationState = viewModel.meditationState.value
        assertFalse(meditationState.isPlaying)

        val soundscapesState = viewModel.soundscapesState.value
        assertFalse(soundscapesState.isPlaying)
    }

    @Test
    fun `updateMindIntention updates intention state`() = runTest {
        viewModel.updateMindIntention("Test intention")
        assertEquals("Test intention", viewModel.mindIntention.value)
    }

    @Test
    fun `cycleMindPrompt updates prompt index`() = runTest {
        val initialIndex = viewModel.mindPromptIndex.value
        viewModel.cycleMindPrompt()
        val newIndex = viewModel.mindPromptIndex.value
        assertTrue(newIndex != initialIndex)
    }

    @Test
    fun `breathing technique selection and duration update`() = runTest {
        viewModel.selectBreathingTechnique(BreathingTechniqueId.BOX)
        assertEquals(BreathingTechniqueId.BOX, viewModel.breathingState.value.technique)

        viewModel.setBreathingDuration(5)
        assertEquals(5, viewModel.breathingState.value.durationMinutes)
    }

    @Test
    fun `meditation session selection and play toggle`() = runTest {
        val session = com.zoewave.probase.gotmind.data.catalog.ZenCatalog.featuredMeditation
        viewModel.selectMeditationSession(session, autoPlay = false)
        assertEquals(session, viewModel.meditationState.value.currentSession)
        assertFalse(viewModel.meditationState.value.isPlaying)

        viewModel.toggleMeditationPlay()
        assertTrue(viewModel.meditationState.value.isPlaying)

        viewModel.toggleMeditationPlay()
        assertFalse(viewModel.meditationState.value.isPlaying)
    }

    @Test
    fun `soundscape toggling updates active sounds`() = runTest {
        val sound = com.zoewave.probase.gotmind.model.calm.SoundscapeId.OCEAN_WAVES
        // Initial state has OCEAN_WAVES and GENTLE_RAINFALL
        assertTrue(viewModel.soundscapesState.value.activeSounds.contains(sound))

        // Toggle off OCEAN_WAVES
        viewModel.toggleSoundscape(sound)
        assertFalse(viewModel.soundscapesState.value.activeSounds.contains(sound))

        // Toggle off GENTLE_RAINFALL
        val rain = com.zoewave.probase.gotmind.model.calm.SoundscapeId.GENTLE_RAINFALL
        viewModel.toggleSoundscape(rain)
        assertTrue(viewModel.soundscapesState.value.activeSounds.isEmpty())
        assertFalse(viewModel.soundscapesState.value.isPlaying)
    }

    @Test
    fun `quiet time minutes selection and timer toggle`() = runTest {
        viewModel.pickQuietMinutes(10)
        assertEquals(10, viewModel.quietTimeState.value.selectedMinutes)
        assertEquals(600, viewModel.quietTimeState.value.remainingSeconds)

        viewModel.toggleQuietTimer()
        assertTrue(viewModel.quietTimeState.value.isRunning)

        viewModel.toggleQuietTimer()
        assertFalse(viewModel.quietTimeState.value.isRunning)
    }

    @Test
    fun `mindfulness exercise step navigation`() = runTest {
        viewModel.selectMindfulnessExercise("sense_54321")
        assertEquals(0, viewModel.mindfulnessState.value.currentStepIndex)

        viewModel.nextMindfulnessStep()
        assertEquals(1, viewModel.mindfulnessState.value.currentStepIndex)

        viewModel.prevMindfulnessStep()
        assertEquals(0, viewModel.mindfulnessState.value.currentStepIndex)
    }
}