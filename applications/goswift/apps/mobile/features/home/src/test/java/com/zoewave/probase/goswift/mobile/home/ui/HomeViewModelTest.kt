package com.zoewave.probase.goswift.mobile.home.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.data.caffeine.CaffeineDecayEngine
import com.zoewave.probase.goswift.data.caffeine.DeterministicCaffeineDecayEngine
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthPermissionState
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val decayEngine: CaffeineDecayEngine = DeterministicCaffeineDecayEngine()
    private val shotRepository = mockk<ShotRepository>()
    private val preferencesRepository = mockk<PreferencesRepository>()
    private val healthRepository = mockk<HealthRepository>(relaxed = true)
    private val hydrationRepository = mockk<HydrationRepository>(relaxed = true)
    private val nutritionRepository = mockk<NutritionRepository>(relaxed = true)

    private val mockShots = MutableStateFlow<List<CaffeineShot>>(emptyList())
    private val limitFlow = MutableStateFlow(400.0)
    private val halfLifeFlow = MutableStateFlow(5.0)
    private val sleepThresholdFlow = MutableStateFlow(50.0)
    private val quantumFlow = MutableStateFlow(15.0)
    private val hydrationTargetFlow = MutableStateFlow(2400)
    private val disclaimerFlow = MutableStateFlow(false)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockShots.value = emptyList()
        every { shotRepository.getAllShots() } returns mockShots
        coEvery { shotRepository.addShot(any()) } answers {
            val shot = firstArg<CaffeineShot>()
            mockShots.value = mockShots.value + shot
        }
        every { preferencesRepository.dailyLimitMg } returns limitFlow
        every { preferencesRepository.halfLifeHours } returns halfLifeFlow
        every { preferencesRepository.sleepThresholdMg } returns sleepThresholdFlow
        every { preferencesRepository.microdoseQuantumMg } returns quantumFlow
        every { preferencesRepository.hydrationTargetMl } returns hydrationTargetFlow
        every { preferencesRepository.disclaimerAccepted } returns disclaimerFlow
        coEvery { preferencesRepository.setDisclaimerAccepted(any()) } answers {
            disclaimerFlow.value = firstArg()
        }
        every { healthRepository.permissionState } returns MutableStateFlow(
            HealthPermissionState(
                availability = HealthConnectAvailability.NOT_SUPPORTED,
                grantedPermissions = emptySet(),
                requiredCorePermissions = emptySet(),
                isCoreSyncAuthorized = false,
                isHistoryReadSupported = false,
                isHistoryReadGranted = false,
                isBackgroundReadSupported = false,
                isBackgroundReadGranted = false
            )
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is zero remaining caffeine with configured preferences`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine, shotRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.remainingMg).isEqualTo(0.0)
        assertThat(state.limitMg).isEqualTo(400.0)
        assertThat(state.halfLifeHours).isEqualTo(5.0)
        assertThat(state.disclaimerAccepted).isFalse()
    }

    @Test
    fun `logIntake increases remaining caffeine and dual-writes to NutritionRepository`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(
            decayEngine = decayEngine,
            shotRepository = shotRepository,
            preferencesRepository = preferencesRepository,
            healthRepository = healthRepository,
            hydrationRepository = hydrationRepository,
            nutritionRepository = nutritionRepository
        )

        viewModel.logIntake(100.0, "Espresso")
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(abs(viewModel.uiState.value.remainingMg - 100.0) < 0.2).isTrue()
        assertThat(viewModel.uiState.value.dailyConsumedMg).isEqualTo(100.0)
        coVerify(exactly = 1) { nutritionRepository.addCaffeineRecord(100.0, "Espresso", any()) }
    }

    @Test
    fun `dismissDisclaimer persists acceptance in PreferencesRepository`() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(decayEngine, shotRepository, preferencesRepository)
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value.disclaimerAccepted).isFalse()

        viewModel.dismissDisclaimer()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.uiState.value.disclaimerAccepted).isTrue()
        coVerify(exactly = 1) { preferencesRepository.setDisclaimerAccepted(true) }
    }

    @Test
    fun `refreshEstimate counts remaining caffeine down as time passes`() = runTest(testDispatcher) {
        val loggedAt = Instant.parse("2026-12-25T12:00:00Z")
        mockShots.value = listOf(CaffeineShot(id = "s1", mg = 100, timestamp = loggedAt.toEpochMilli()))
        val viewModel = HomeViewModel(decayEngine, shotRepository, preferencesRepository)
        viewModel.clock = Clock.fixed(loggedAt, ZoneOffset.UTC)
        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.uiState.value.remainingMg).isWithin(0.01).of(100.0)

        viewModel.clock = Clock.fixed(loggedAt.plus(Duration.ofHours(5)), ZoneOffset.UTC)
        viewModel.refreshEstimate()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.uiState.value.remainingMg).isWithin(0.01).of(50.0)
    }
}
