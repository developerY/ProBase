package com.zoewave.probase.goswift.mobile.healthsync.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.health.DailyActivitySummary
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthDataResult
import com.zoewave.probase.goswift.data.health.HealthPermissionState
import com.zoewave.probase.goswift.data.health.HealthRepository
import com.zoewave.probase.goswift.data.health.HeartRateSample
import com.zoewave.probase.goswift.data.health.HrvSample
import com.zoewave.probase.goswift.data.health.SleepStageType
import com.zoewave.probase.goswift.data.health.SleepSummary
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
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

@OptIn(ExperimentalCoroutinesApi::class)
class HealthSyncViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val healthRepository = mockk<HealthRepository>(relaxed = true)
    private val fixedNow = Instant.parse("2026-12-23T15:00:00Z")
    private val fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC)

    private val permissionStateFlow = MutableStateFlow(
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

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { healthRepository.permissionState } returns permissionStateFlow
        coEvery { healthRepository.refreshPermissionState() } answers { permissionStateFlow.value }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `initial state has correct disconnected default values`() = runTest(testDispatcher) {
        val viewModel = HealthSyncViewModel(healthRepository, fixedClock)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isSdkAvailable).isFalse()
        assertThat(state.isGranted).isFalse()
        assertThat(state.totalSleepMinutes).isNull()
        assertThat(state.latestHeartRateBpm).isNull()
    }

    @Test
    fun `authorized state loads sleep stages, heart rate, HRV, and daily steps`() = runTest(testDispatcher) {
        val perms = setOf("android.permission.health.READ_SLEEP", "android.permission.health.WRITE_HYDRATION")
        coEvery { healthRepository.getHeartRateSamples(any(), any()) } returns HealthDataResult.Success(
            listOf(HeartRateSample(fixedNow.minusSeconds(120), 62L, "com.google.android.apps.fitness"))
        )
        coEvery { healthRepository.getHrvSamples(any(), any()) } returns HealthDataResult.Success(
            listOf(HrvSample(fixedNow.minusSeconds(180), 54.0, "com.google.android.apps.fitness"))
        )
        coEvery { healthRepository.getSleepSessions(any(), any()) } returns HealthDataResult.Success(
            listOf(
                SleepSummary(
                    sessionId = "sleep-1",
                    startTime = fixedNow.minus(Duration.ofHours(8)),
                    endTime = fixedNow.minus(Duration.ofMinutes(30)),
                    totalDuration = Duration.ofMinutes(450),
                    stagesSummary = mapOf(
                        SleepStageType.DEEP to Duration.ofMinutes(95),
                        SleepStageType.REM to Duration.ofMinutes(110)
                    ),
                    sourceAppPackage = "com.google.android.apps.fitness"
                )
            )
        )
        coEvery { healthRepository.getDailyActivitySummary(any(), any()) } returns HealthDataResult.Success(
            DailyActivitySummary(
                startTime = fixedNow.minus(Duration.ofHours(10)),
                endTime = fixedNow,
                totalSteps = 6_420L,
                activeCaloriesKcal = 0.0
            )
        )

        val viewModel = HealthSyncViewModel(healthRepository, fixedClock)
        permissionStateFlow.value = HealthPermissionState(
            availability = HealthConnectAvailability.AVAILABLE,
            grantedPermissions = perms,
            requiredCorePermissions = perms,
            isCoreSyncAuthorized = true,
            isHistoryReadSupported = false,
            isHistoryReadGranted = false,
            isBackgroundReadSupported = false,
            isBackgroundReadGranted = false
        )
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isSdkAvailable).isTrue()
        assertThat(state.isGranted).isTrue()
        assertThat(state.isWriteBackAuthorized).isTrue()
        assertThat(state.latestHeartRateBpm).isEqualTo(62L)
        assertThat(state.latestHrvMs).isEqualTo(54.0)
        assertThat(state.totalSleepMinutes).isEqualTo(450L)
        assertThat(state.deepSleepMinutes).isEqualTo(95L)
        assertThat(state.remSleepMinutes).isEqualTo(110L)
        assertThat(state.stepCount).isEqualTo(6_420L)
    }

    @Test
    fun `revokePermissions delegates to HealthRepository`() = runTest(testDispatcher) {
        val viewModel = HealthSyncViewModel(healthRepository, fixedClock)
        viewModel.revokePermissions()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { healthRepository.revokeAllHealthPermissions() }
    }
}
