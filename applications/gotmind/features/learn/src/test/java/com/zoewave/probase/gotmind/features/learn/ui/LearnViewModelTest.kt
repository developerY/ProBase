package com.zoewave.probase.gotmind.features.learn.ui

import com.zoewave.probase.gotmind.analytics.AnalyticsEvent
import com.zoewave.probase.gotmind.analytics.FirebaseAnalyticsHelper
import com.zoewave.probase.gotmind.data.repository.LearnPreferencesRepository
import com.zoewave.probase.gotmind.data.repository.LearnSyncOutcome
import com.zoewave.probase.gotmind.data.repository.LearnSyncRepository
import com.zoewave.probase.gotmind.features.learn.audio.LearnAmbientAudioController
import com.zoewave.probase.gotmind.model.learn.LearnContainerTone
import com.zoewave.probase.gotmind.model.learn.LearnCrossword
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClues
import com.zoewave.probase.gotmind.model.learn.LearnDailyWord
import com.zoewave.probase.gotmind.model.learn.LearnKnowledgeCheck
import com.zoewave.probase.gotmind.model.learn.LearnLesson
import com.zoewave.probase.gotmind.model.learn.LearnLessonPoint
import com.zoewave.probase.gotmind.model.learn.LearnPath
import com.zoewave.probase.gotmind.model.learn.LearnQuizChoice
import com.zoewave.probase.gotmind.model.learn.LearnSoundscape
import com.zoewave.probase.gotmind.model.learn.LearnSubjectCategory
import com.zoewave.probase.gotmind.model.learn.LearnUserLearningState
import com.zoewave.probase.gotmind.model.learn.LearnVocabularyWord
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class LearnViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val prefsFlow = MutableStateFlow(LearnUserLearningState())
    private val subjectsFlow = MutableStateFlow<List<LearnSubjectCategory>>(emptyList())
    private val pathsFlow = MutableStateFlow<List<LearnPath>>(emptyList())
    private val lessonsFlow = MutableStateFlow<List<LearnLesson>>(emptyList())
    private val dailyWordsFlow = MutableStateFlow<List<LearnDailyWord>>(emptyList())
    private val vocabFlow = MutableStateFlow<List<LearnVocabularyWord>>(emptyList())
    private val wordOfDayFlow = MutableStateFlow<LearnVocabularyWord?>(null)
    private val crosswordsFlow = MutableStateFlow<List<LearnCrossword>>(emptyList())
    private val dailyDiscoveryFlow = MutableStateFlow<LearnLesson?>(null)
    private val allInterestsFlow = MutableStateFlow(LearnPreferencesRepository.DEFAULT_INTERESTS)

    private val mockSyncRepository = mockk<LearnSyncRepository>(relaxed = true)
    private val mockStore = mockk<LearnPreferencesRepository>(relaxed = true)
    private val mockAudio = mockk<LearnAmbientAudioController>(relaxed = true)
    private val mockAnalytics = mockk<FirebaseAnalyticsHelper>(relaxed = true)

    private lateinit var viewModel: LearnViewModel

    private val sampleLesson = LearnLesson(
        id = "ocean_tides",
        subjectId = "science",
        categoryLabel = "DAILY DISCOVERY",
        title = "How Ocean Tides Work",
        hook = "Lunar gravity sculpts global tides.",
        readMinutes = 2,
        remoteImageUrl = "https://cdn.gotmind.app/v1/assets/img_learn_ocean_tides.4a8813f6.webp",
        imageContentDescription = "Ocean shoreline",
        points = listOf(LearnLessonPoint(1, "Gravity", "Moon pull")),
        knowledgeCheck = LearnKnowledgeCheck(
            question = "Why two high tides?",
            choices = listOf(LearnQuizChoice("Gravity & inertia", true)),
            explanation = "Two bulges"
        )
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        every { mockStore.userStateFlow } returns prefsFlow
        every { mockSyncRepository.subjectsFlow } returns subjectsFlow
        every { mockSyncRepository.pathsFlow } returns pathsFlow
        every { mockSyncRepository.lessonsFlow } returns lessonsFlow
        every { mockSyncRepository.dailyWordsFlow } returns dailyWordsFlow
        every { mockSyncRepository.vocabularyWordsFlow } returns vocabFlow
        every { mockSyncRepository.wordOfTheDayFlow } returns wordOfDayFlow
        every { mockSyncRepository.crosswordsFlow } returns crosswordsFlow
        every { mockSyncRepository.dailyDiscoveryLessonFlow } returns dailyDiscoveryFlow
        every { mockSyncRepository.allInterestsFlow } returns allInterestsFlow
        coEvery { mockSyncRepository.ensureSeededIfEmpty() } returns true
        coEvery { mockSyncRepository.syncIfNeeded(any()) } returns LearnSyncOutcome.UpToDate(1)

        viewModel = LearnViewModel(mockSyncRepository, mockStore, mockAudio, mockAnalytics)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test Learn ViewModel Unit Tests - initial sync and repository flow observation`() = runTest(testDispatcher) {
        val jobs = listOf(
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.lessons.collect() },
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.subjects.collect() },
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.crosswords.collect() },
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.dailyDiscoveryLesson.collect() }
        )

        lessonsFlow.value = listOf(sampleLesson)
        dailyDiscoveryFlow.value = sampleLesson
        subjectsFlow.value = listOf(
            LearnSubjectCategory(
                id = "science",
                title = "Science",
                subtitle = "Cosmos",
                containerTone = LearnContainerTone.SURFACE_VARIANT_PRIMARY,
                defaultLessonId = "ocean_tides"
            )
        )
        crosswordsFlow.value = listOf(
            LearnCrossword(
                id = "cw_cosmic_01",
                title = "Cosmic Tides",
                difficulty = "Gentle",
                publishDate = "2026-12-21",
                width = 3,
                height = 3,
                solutionGrid = listOf("SEA", "ORB", "SUN"),
                clues = LearnCrosswordClues(emptyList(), emptyList())
            )
        )

        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { mockSyncRepository.ensureSeededIfEmpty() }
        coVerify { mockSyncRepository.syncIfNeeded(false) }
        assertFalse(viewModel.isSyncing.value)
        assertFalse(viewModel.isOfflineCached.value)
        assertEquals(1, viewModel.lessons.value.size)
        assertEquals("ocean_tides", viewModel.findLessonById("ocean_tides")?.id)
        assertEquals(1, viewModel.subjects.value.size)
        assertEquals(1, viewModel.crosswords.value.size)

        val state = viewModel.userState.value
        assertNotNull(state)
        assertEquals(22 + state.completedLessonIds.size, state.totalCompletedCount)
        jobs.forEach { it.cancel() }
    }

    @Test
    fun `test Learn ViewModel Unit Tests - refreshCatalog sets offline fallback when sync fails`() = runTest(testDispatcher) {
        testDispatcher.scheduler.advanceUntilIdle()
        coEvery { mockSyncRepository.syncIfNeeded(true) } returns LearnSyncOutcome.Failed(RuntimeException("Offline"))

        viewModel.refreshCatalog(force = true)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.isOfflineCached.value)
        assertFalse(viewModel.isSyncing.value)
    }

    @Test
    fun `test Learn ViewModel Unit Tests - mark lesson completed logs analytics`() = runTest(testDispatcher) {
        viewModel.markLessonCompleted("ocean_tides")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { mockStore.markLessonCompleted("ocean_tides") }
        verify { mockAnalytics.logEvent(AnalyticsEvent(type = "learn_lesson_complete")) }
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
        assertFalse(viewModel.isPlayingSound.value)
        verify { mockAudio.stop() }
    }
}
