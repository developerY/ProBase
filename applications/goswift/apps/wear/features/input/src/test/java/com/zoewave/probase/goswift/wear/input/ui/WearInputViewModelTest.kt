package com.zoewave.probase.goswift.wear.input.ui

import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class WearInputViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fixedNow = Instant.parse("2026-12-23T15:00:00Z")
    private val fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AddShotViewModel quickLogShot persists to ShotRepository, dual-writes caffeine, and invokes callback`() = runTest(testDispatcher) {
        val shotRepo = mockk<ShotRepository>(relaxed = true)
        val nutritionRepo = mockk<NutritionRepository>(relaxed = true)
        val viewModel = AddShotViewModel(shotRepo, nutritionRepo)
        var completed = false

        viewModel.quickLogShot(mgValue = 80, sourceName = "Espresso 80mg") {
            completed = true
        }
        advanceUntilIdle()

        assertThat(completed).isTrue()
        assertThat(viewModel.uiState.value.isSuccess).isTrue()
        coVerify(exactly = 1) { shotRepo.addShot(match { it.mg == 80 && it.sourceName == "Espresso 80mg" }) }
        coVerify(exactly = 1) { nutritionRepo.addCaffeineRecord(80.0, "Espresso 80mg", any()) }
    }

    @Test
    fun `HydrationViewModel adjusts hydration target using CaffeineDecayEngine and persists quickLogWater`() = runTest(testDispatcher) {
        val hydrationRepo = mockk<HydrationRepository>(relaxed = true)
        val shotRepo = mockk<ShotRepository>()
        val prefsRepo = mockk<PreferencesRepository>()
        coEvery { hydrationRepo.getHydrationRecords(any(), any()) } returns emptyList()
        every { prefsRepo.hydrationTargetMl } returns flowOf(2000)
        every { prefsRepo.halfLifeHours } returns flowOf(5.0)
        // 100 mg taken right at fixedNow -> +0.25 L offset -> 2.25 L target
        every { shotRepo.getAllShots() } returns flowOf(
            listOf(CaffeineShot(id = "c1", mg = 100, timestamp = fixedNow.toEpochMilli()))
        )

        val viewModel = HydrationViewModel(
            hydrationRepository = hydrationRepo,
            shotRepository = shotRepo,
            decayEngine = DeterministicCaffeineDecayEngine(),
            preferencesRepository = prefsRepo,
            fixedClock = fixedClock
        )

        val job = launch { viewModel.uiState.first { it is HydrationUiState.Success } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as HydrationUiState.Success
        assertThat(state.targetLiters).isWithin(0.01).of(2.25)

        var waterSaved = false
        viewModel.quickLogWater(0.25) { waterSaved = true }
        advanceUntilIdle()

        assertThat(waterSaved).isTrue()
        coVerify(exactly = 1) { hydrationRepo.addHydrationRecord(0.25, fixedNow) }
        job.cancel()
    }

    @Test
    fun `NutritionViewModel filters zero-calorie caffeine records from meal logs`() = runTest(testDispatcher) {
        val nutritionRepo = mockk<NutritionRepository>(relaxed = true)
        val caffeineOnlyRecord = mockk<NutritionRecord> {
            every { energy } returns null
            every { caffeine } returns Mass.milligrams(80.0)
            every { name } returns "Espresso"
            every { startTime } returns fixedNow.minusSeconds(60)
            every { metadata } returns mockk<Metadata> { every { id } returns "caff-1" }
        }
        val mealRecord = mockk<NutritionRecord> {
            every { energy } returns Energy.kilocalories(350.0)
            every { caffeine } returns null
            every { name } returns "Oatmeal"
            every { startTime } returns fixedNow
            every { metadata } returns mockk<Metadata> { every { id } returns "meal-1" }
        }
        coEvery { nutritionRepo.getNutritionRecords(any(), any()) } returns listOf(caffeineOnlyRecord, mealRecord)

        val viewModel = NutritionViewModel(nutritionRepo, fixedClock)
        val job = launch { viewModel.uiState.first { it is NutritionUiState.Success } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as NutritionUiState.Success
        assertThat(state.dailyCalories).isEqualTo(350.0)
        assertThat(state.recentMeals).hasSize(1)
        assertThat(state.recentMeals.single().name).isEqualTo("Oatmeal")
        job.cancel()
    }
}
