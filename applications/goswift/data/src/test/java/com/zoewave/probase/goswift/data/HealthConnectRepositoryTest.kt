package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.goswift.data.health.HealthConnectAvailability
import com.zoewave.probase.goswift.data.health.HealthConnectRepositoryImpl
import com.zoewave.probase.goswift.data.health.HealthDataResult
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class HealthConnectRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val fixedNow = Instant.parse("2026-12-23T18:00:00Z")
    private val fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC)
    private lateinit var repository: HealthConnectRepositoryImpl

    @Before
    fun setup() {
        mockkObject(HealthConnectClient.Companion)
        repository = HealthConnectRepositoryImpl(context, fixedClock)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `requiredPermissions matches all 8 declared Play Store Health Connect permissions`() = runTest {
        val expected = setOf(
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class),
            HealthPermission.getWritePermission(NutritionRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getWritePermission(HydrationRecord::class)
        )

        val requestSet = repository.buildSafePermissionRequestSet()
        assertThat(requestSet).hasSize(8)
        assertThat(requestSet).containsExactlyElementsIn(expected)
    }

    @Test
    fun `resolveSafeWindow clamps requests older than 30 days when history read is not granted`() {
        val fortyFiveDaysAgo = fixedNow.minus(Duration.ofDays(45))
        val (clampedStart, isClamped) = repository.resolveSafeWindow(
            startTime = fortyFiveDaysAgo,
            endTime = fixedNow,
            isHistoryReadGranted = false
        )

        assertThat(isClamped).isTrue()
        assertThat(clampedStart).isEqualTo(fixedNow.minus(Duration.ofDays(29).plusHours(23)))
    }

    @Test
    fun `resolveSafeWindow preserves requests inside 30-day foreground window without clamping`() {
        val sevenDaysAgo = fixedNow.minus(Duration.ofDays(7))
        val (safeStart, isClamped) = repository.resolveSafeWindow(
            startTime = sevenDaysAgo,
            endTime = fixedNow,
            isHistoryReadGranted = false
        )

        assertThat(isClamped).isFalse()
        assertThat(safeStart).isEqualTo(sevenDaysAgo)
    }

    @Test
    fun `reads return SdkUnavailable when Health Connect provider is unavailable`() = runTest {
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_UNAVAILABLE

        val state = repository.refreshPermissionState()
        assertThat(state.availability).isEqualTo(HealthConnectAvailability.NOT_SUPPORTED)

        val result = repository.getSleepSessions(fixedNow.minus(Duration.ofHours(24)), fixedNow)
        assertThat(result).isEqualTo(HealthDataResult.SdkUnavailable)
    }

    @Test
    fun `SecurityException from HealthConnectClient maps cleanly to PermissionDenied`() = runTest {
        val mockClient = mockk<HealthConnectClient>()
        val mockPermController = mockk<PermissionController>()
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_AVAILABLE
        every { HealthConnectClient.getOrCreate(context) } returns mockClient
        every { mockClient.permissionController } returns mockPermController
        coEvery { mockPermController.getGrantedPermissions() } returns emptySet()
        coEvery { mockClient.readRecords(any<ReadRecordsRequest<StepsRecord>>()) } throws SecurityException("Denied")

        val result = repository.getDailyActivitySummary(fixedNow.minus(Duration.ofDays(60)), fixedNow)
        assertThat(result).isEqualTo(HealthDataResult.PermissionDenied)
    }

    @Test
    fun `clamped read sets isClampedTo30Days true on Success result`() = runTest {
        val mockClient = mockk<HealthConnectClient>()
        val mockResponse = mockk<ReadRecordsResponse<StepsRecord>>()
        every { HealthConnectClient.getSdkStatus(context) } returns HealthConnectClient.SDK_AVAILABLE
        every { HealthConnectClient.getOrCreate(context) } returns mockClient
        every { mockResponse.records } returns emptyList()
        coEvery { mockClient.readRecords(any<ReadRecordsRequest<StepsRecord>>()) } returns mockResponse

        val result = repository.getDailyActivitySummary(fixedNow.minus(Duration.ofDays(60)), fixedNow)
        assertThat(result).isInstanceOf(HealthDataResult.Success::class.java)
        val success = result as HealthDataResult.Success
        assertThat(success.isClampedTo30Days).isTrue()
        assertThat(success.data.totalSteps).isEqualTo(0L)
    }
}
