package com.zoewave.probase.goswift.mobile.healthsync.ui

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthPermissionState
import com.zoewave.probase.goswift.data.health.HealthRepository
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

@OptIn(ExperimentalCoroutinesApi::class)
class HealthSyncViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val healthRepository = mockk<HealthRepository>()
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
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `initial state has correct default values`() = runTest(testDispatcher) {
        val viewModel = HealthSyncViewModel(healthRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isSdkAvailable).isFalse()
        assertThat(state.isGranted).isFalse()
        assertThat(state.latestHeartRateBpm).isNull()
        assertThat(state.latestHrvMs).isNull()
        assertThat(state.totalSleepMinutes).isNull()
        assertThat(state.isLoading).isFalse()
    }
}
