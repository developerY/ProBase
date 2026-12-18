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
        `when`(mockAppSettingsRepo.dailyReminderEnabledFlow).thenReturn(flowOf(true))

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
}