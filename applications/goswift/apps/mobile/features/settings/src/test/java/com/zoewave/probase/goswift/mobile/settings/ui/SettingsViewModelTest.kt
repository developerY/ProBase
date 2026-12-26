package com.zoewave.probase.goswift.mobile.settings.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.ThemeMode
import com.zoewave.probase.goswift.data.ThemeRepository
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import com.zoewave.probase.goswift.data.caffeine.UserCalculatorProfile
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val shotRepository = mockk<ShotRepository>(relaxed = true)
    private val themeRepository = mockk<ThemeRepository>(relaxed = true)
    private val preferencesRepository = mockk<PreferencesRepository>(relaxed = true)

    private val shotsFlow = MutableStateFlow<List<CaffeineShot>>(emptyList())
    private val themeFlow = MutableStateFlow(ThemeMode.SYSTEM)
    private val limitFlow = MutableStateFlow(400.0)
    private val halfLifeFlow = MutableStateFlow(5.0)
    private val sleepThresholdFlow = MutableStateFlow(50.0)
    private val hydrationTargetFlow = MutableStateFlow(2400)
    private val quantumFlow = MutableStateFlow(15.0)
    private val unitSystemFlow = MutableStateFlow(MeasurementUnitSystem.METRIC)
    private val profileFlow = MutableStateFlow(UserCalculatorProfile())
    private val curfewFlow = MutableStateFlow(false)
    private val advisoryFlow = MutableStateFlow(true)
    private val hapticsFlow = MutableStateFlow(true)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        shotsFlow.value = emptyList()
        every { shotRepository.getAllShots() } returns shotsFlow
        every { themeRepository.themeMode } returns themeFlow
        every { preferencesRepository.dailyLimitMg } returns limitFlow
        every { preferencesRepository.halfLifeHours } returns halfLifeFlow
        every { preferencesRepository.sleepThresholdMg } returns sleepThresholdFlow
        every { preferencesRepository.hydrationTargetMl } returns hydrationTargetFlow
        every { preferencesRepository.microdoseQuantumMg } returns quantumFlow
        every { preferencesRepository.unitSystem } returns unitSystemFlow
        every { preferencesRepository.calculatorProfile } returns profileFlow
        every { preferencesRepository.curfewEnabled } returns curfewFlow
        every { preferencesRepository.aiAdvisoryEnabled } returns advisoryFlow
        every { preferencesRepository.hapticsEnabled } returns hapticsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `reflects teenager calculator profile suggestion and applies reference limits`() = runTest(testDispatcher) {
        profileFlow.value = UserCalculatorProfile(ageYears = 17, weightKg = 60.0)
        val viewModel = SettingsViewModel(shotRepository, themeRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.uiState.value.referenceSuggestion.suggestedDailyLimitMg).isEqualTo(100.0)
        assertThat(viewModel.uiState.value.referenceSuggestion.suggestedHydrationTargetMl).isEqualTo(1800)

        viewModel.onApplySuggestedLimit(100.0, 1800)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { preferencesRepository.setDailyLimitMg(100.0) }
        coVerify(exactly = 1) { preferencesRepository.setHydrationTargetMl(1800) }
    }

    @Test
    fun `updates theme mode and rounds PK slider parameters cleanly`() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(shotRepository, themeRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateThemeMode(ThemeMode.DARK)
        viewModel.updateDailyLimitMg(348.0) // rounds to 350.0
        viewModel.updateHalfLifeHours(6.24) // rounds to 6.0
        viewModel.updateSleepThresholdMg(42.0) // rounds to 40.0
        testDispatcher.scheduler.advanceUntilIdle()

        verify(exactly = 1) { themeRepository.setThemeMode(ThemeMode.DARK) }
        coVerify(exactly = 1) { preferencesRepository.setDailyLimitMg(350.0) }
        coVerify(exactly = 1) { preferencesRepository.setHalfLifeHours(6.0) }
        coVerify(exactly = 1) { preferencesRepository.setSleepThresholdMg(40.0) }
    }

    @Test
    fun `exportLogsAsJson serializes logged shots and deleteAllLogs clears repository`() = runTest(testDispatcher) {
        shotsFlow.value = listOf(
            CaffeineShot(
                id = "s-101",
                mg = 80,
                timestamp = 1_766_500_000_000L,
                sourceName = "Double \"Shot\"",
                isPlanned = false
            )
        )
        coEvery { shotRepository.deleteAllShots() } answers { shotsFlow.value = emptyList() }

        val viewModel = SettingsViewModel(shotRepository, themeRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value.loggedShotCount).isEqualTo(1)

        viewModel.exportLogsAsJson()
        testDispatcher.scheduler.advanceUntilIdle()

        val json = viewModel.uiState.value.exportJsonPayload
        assertThat(json).isNotNull()
        assertThat(json).contains("\"app\": \"GoSwift\"")
        assertThat(json).contains("\"mg\": 80")
        assertThat(json).contains("Double \\\"Shot\\\"")

        viewModel.deleteAllLogs()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { shotRepository.deleteAllShots() }
        assertThat(viewModel.uiState.value.loggedShotCount).isEqualTo(0)
    }

    @Test
    fun `deleteAllLogs also clears local water and meal logs`() = runTest(testDispatcher) {
        val waterCount = MutableStateFlow(2)
        val mealCount = MutableStateFlow(1)
        val hydrationRepository = mockk<HydrationRepository>()
        val nutritionRepository = mockk<NutritionRepository>()
        every { hydrationRepository.observeLocalLogCount() } returns waterCount
        every { nutritionRepository.observeLocalLogCount() } returns mealCount
        coEvery { hydrationRepository.deleteAllLocalLogs() } answers { waterCount.value = 0 }
        coEvery { nutritionRepository.deleteAllLocalLogs() } answers { mealCount.value = 0 }

        val viewModel = SettingsViewModel(
            shotRepository, themeRepository, preferencesRepository,
            mockk<HealthRepository>(relaxed = true), hydrationRepository, nutritionRepository
        )
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value.hasLocalLogs).isTrue() // water and meals only

        viewModel.deleteAllLogs()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.uiState.value.hasLocalLogs).isFalse()
    }
}
