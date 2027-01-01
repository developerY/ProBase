package com.zoewave.probase.goswift.mobile.shots.ui

import java.time.ZoneId
import java.time.LocalDate
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.AdvisorySummaryResult
import com.zoewave.probase.goswift.data.caffeine.DeterministicAdvisoryFallback
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class ShotsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val repository = mockk<ShotRepository>()
    private val preferencesRepository = mockk<PreferencesRepository>()
    private val nutritionRepository = mockk<NutritionRepository>(relaxed = true)
    private val advisoryAiService = DeterministicAdvisoryFallback()
    private val decayEngine = DeterministicCaffeineDecayEngine()
    private val shotsFlow = MutableStateFlow<List<CaffeineShot>>(emptyList())

    private val curfewFlow = MutableStateFlow(false)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        shotsFlow.value = emptyList()
        every { repository.getAllShots() } returns shotsFlow
        coEvery { repository.addShot(any()) } answers {
            shotsFlow.value = shotsFlow.value + firstArg<CaffeineShot>()
        }
        coEvery { repository.deleteShot(any()) } answers {
            val id = firstArg<String>()
            shotsFlow.value = shotsFlow.value.filterNot { it.id == id }
        }
        every { preferencesRepository.dailyLimitMg } returns flowOf(400.0)
        every { preferencesRepository.halfLifeHours } returns flowOf(5.0)
        every { preferencesRepository.sleepThresholdMg } returns flowOf(50.0)
        every { preferencesRepository.microdoseQuantumMg } returns flowOf(20.0)
        every { preferencesRepository.aiAdvisoryEnabled } returns flowOf(true)
        every { preferencesRepository.cloudAiConsentGranted } returns flowOf(false)
        every { preferencesRepository.curfewEnabled } returns curfewFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `empty repository emits emptyList without fake doses`() = runTest(testDispatcher) {
        val viewModel = ShotsViewModel(repository, advisoryAiService)
        val job = launch { viewModel.uiState.first { it is ShotsUiState.Success } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as ShotsUiState.Success
        assertThat(state.shots).isEmpty()
        assertThat(state.todayGroup).isNull()
        assertThat(state.earlierItems).isEmpty()
        job.cancel()
    }

    @Test
    fun `groups today and earlier history and generates deterministic advisory`() = runTest(testDispatcher) {
        val now = Instant.now()
        val threeDaysAgo = now.minus(3, ChronoUnit.DAYS)
        shotsFlow.value = listOf(
            CaffeineShot(id = "today-1", mg = 80, timestamp = now.toEpochMilli(), sourceName = "Espresso"),
            CaffeineShot(id = "old-1", mg = 65, timestamp = threeDaysAgo.toEpochMilli(), sourceName = "Cold Brew")
        )

        val viewModel = ShotsViewModel(
            repository = repository,
            advisoryAiService = advisoryAiService,
            preferencesRepository = preferencesRepository,
            decayEngine = decayEngine,
            nutritionRepository = nutritionRepository
        )
        val job = launch { viewModel.uiState.first { it is ShotsUiState.Success } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as ShotsUiState.Success
        assertThat(state.todayGroup).isNotNull()
        assertThat(state.todayGroup!!.totalMg).isEqualTo(80)
        assertThat(state.earlierItems).hasSize(1)
        assertThat(state.advisoryResult).isInstanceOf(AdvisorySummaryResult.FallbackDeterministic::class.java)
        assertThat(state.timelineSeries).isNotEmpty()
        job.cancel()
    }

    @Test
    fun `LogShot and DeleteShot events mutate repository and dual-write logged intakes`() = runTest(testDispatcher) {
        val viewModel = ShotsViewModel(
            repository = repository,
            advisoryAiService = advisoryAiService,
            preferencesRepository = preferencesRepository,
            decayEngine = decayEngine,
            nutritionRepository = nutritionRepository
        )
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onEvent(ShotsUiEvent.LogShot(mg = 40, sourceName = "Green Tea", isPlanned = false))
        advanceUntilIdle()

        val afterLog = viewModel.uiState.value as ShotsUiState.Success
        assertThat(afterLog.shots).hasSize(1)
        coVerify(exactly = 1) { nutritionRepository.addCaffeineRecord(40.0, "Green Tea", any()) }

        val addedId = afterLog.shots.single().id
        viewModel.onEvent(ShotsUiEvent.DeleteShot(addedId))
        advanceUntilIdle()

        val afterDelete = viewModel.uiState.value as ShotsUiState.Success
        assertThat(afterDelete.shots).isEmpty()
        job.cancel()
    }

    @Test
    fun `refreshEstimate counts remaining caffeine down as time passes`() = runTest(testDispatcher) {
        val loggedAt = Instant.parse("2026-12-25T12:00:00Z")
        shotsFlow.value = listOf(CaffeineShot(id = "s1", mg = 100, timestamp = loggedAt.toEpochMilli()))
        val viewModel = ShotsViewModel(repository, advisoryAiService)
        viewModel.clock = Clock.fixed(loggedAt, ZoneOffset.UTC)
        val job = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.clock = Clock.fixed(loggedAt.plus(Duration.ofHours(5)), ZoneOffset.UTC)
        viewModel.refreshEstimate()
        advanceUntilIdle()

        val state = viewModel.uiState.value as ShotsUiState.Success
        assertThat(state.estimatedRemainingMg).isWithin(0.01).of(50.0)
        job.cancel()
    }

    @Test
    fun `curfew switch marks drinks that keep caffeine above the threshold`() = runTest(testDispatcher) {
        val ninePm = LocalDate.now().minusDays(1).atTime(21, 0).atZone(ZoneId.systemDefault()).toInstant()
        shotsFlow.value = listOf(CaffeineShot("late", 100, ninePm.toEpochMilli(), "Coffee"))
        val viewModel = ShotsViewModel(
            repository, advisoryAiService, preferencesRepository, decayEngine, nutritionRepository
        )
        val job = launch { viewModel.uiState.collect {} }

        advanceUntilIdle()
        assertThat((viewModel.uiState.value as ShotsUiState.Success).yesterdayItems.single().curfewNote).isNull()

        curfewFlow.value = true
        advanceUntilIdle()
        assertThat((viewModel.uiState.value as ShotsUiState.Success).yesterdayItems.single().curfewNote)
            .isEqualTo("About 87 mg left at 10 PM, above your 50 mg sleep threshold")
        job.cancel()
    }
}
