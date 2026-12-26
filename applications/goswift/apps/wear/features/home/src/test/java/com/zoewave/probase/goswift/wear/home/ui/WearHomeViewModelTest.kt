package com.zoewave.probase.goswift.wear.home.ui

import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Volume
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import com.zoewave.probase.goswift.data.health.DailyActivitySummary
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.data.health.SleepSummary
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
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

@OptIn(ExperimentalCoroutinesApi::class)
class WearHomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fixedNow = Instant.parse("2026-12-23T14:00:00Z")
    private val fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC)

    private val healthRepository = mockk<HealthRepository>()
    private val hydrationRepository = mockk<HydrationRepository>()
    private val nutritionRepository = mockk<NutritionRepository>()
    private val shotRepository = mockk<ShotRepository>()
    private val preferencesRepository = mockk<PreferencesRepository>()
    private val decayEngine = DeterministicCaffeineDecayEngine()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { hydrationRepository.observeLocalLogCount() } returns flowOf(1)
        every { nutritionRepository.observeLocalLogCount() } returns flowOf(1)
        every { preferencesRepository.dailyLimitMg } returns flowOf(400.0)
        every { preferencesRepository.halfLifeHours } returns flowOf(5.0)
        every { preferencesRepository.sleepThresholdMg } returns flowOf(50.0)
        every { preferencesRepository.hydrationTargetMl } returns flowOf(2000)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `evaluates remaining caffeine with DeterministicCaffeineDecayEngine and aggregates health metrics`() = runTest(testDispatcher) {
        // 100 mg taken exactly 5h (1 half-life) ago -> 50 mg remaining, 100 mg consumed today
        val fiveHoursAgo = fixedNow.minus(Duration.ofHours(5))
        every { shotRepository.getAllShots() } returns MutableStateFlow(
            listOf(CaffeineShot(id = "w1", mg = 100, timestamp = fiveHoursAgo.toEpochMilli(), sourceName = "Espresso"))
        )

        coEvery { healthRepository.getSleepSessions(any(), any()) } returns HealthDataResult.Success(
            listOf(
                SleepSummary(
                    sessionId = "sl-1",
                    startTime = fixedNow.minus(Duration.ofHours(10)),
                    endTime = fixedNow.minus(Duration.ofHours(2).plusMinutes(30)),
                    totalDuration = Duration.ofMinutes(450),
                    sourceAppPackage = "com.google.android.wearable"
                )
            )
        )
        coEvery { healthRepository.getDailyActivitySummary(any(), any()) } returns HealthDataResult.Success(
            DailyActivitySummary(fixedNow.minus(Duration.ofHours(8)), fixedNow, totalSteps = 4_800L, activeCaloriesKcal = 0.0)
        )

        val mockHydration = mockk<HydrationRecord> {
            every { volume } returns Volume.liters(0.75)
        }
        coEvery { hydrationRepository.getHydrationRecords(any(), any()) } returns listOf(mockHydration)

        val mockNutrition = mockk<NutritionRecord> {
            every { energy } returns Energy.kilocalories(420.0)
            every { metadata } returns mockk<Metadata>(relaxed = true)
        }
        coEvery { nutritionRepository.getNutritionRecords(any(), any()) } returns listOf(mockNutrition)

        val viewModel = HomeViewModel(
            healthRepository = healthRepository,
            hydrationRepository = hydrationRepository,
            nutritionRepository = nutritionRepository,
            shotRepository = shotRepository,
            decayEngine = decayEngine,
            preferencesRepository = preferencesRepository,
            fixedClock = fixedClock
        )

        val job = launch { viewModel.uiState.first { it is HomeUiState.Success } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as HomeUiState.Success
        assertThat(state.currentCaffeineMg).isEqualTo(50)
        assertThat(state.dailyConsumedMg).isEqualTo(100)
        assertThat(state.dailyLimitMg).isEqualTo(400)
        assertThat(state.sleepDuration).isEqualTo("7h 30m")
        assertThat(state.stepCount).isEqualTo(4_800L)
        assertThat(state.hydrationMl).isEqualTo(750)
        assertThat(state.hydrationTargetMl).isEqualTo(2000)
        assertThat(state.caloriesIntake).isEqualTo(420.0)
        job.cancel()
    }
}
