package com.zoewave.probase.goswift.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : HealthRepository {

    private val requiredPermissions = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class)
    )

    private val _permissionState = MutableStateFlow(
        HealthPermissionState(
            availability = HealthConnectAvailability.NOT_SUPPORTED,
            grantedPermissions = emptySet(),
            requiredCorePermissions = requiredPermissions,
            isCoreSyncAuthorized = false,
            isHistoryReadSupported = false,
            isHistoryReadGranted = false,
            isBackgroundReadSupported = false,
            isBackgroundReadGranted = false
        )
    )

    override val permissionState: Flow<HealthPermissionState> = _permissionState

    override suspend fun refreshPermissionState(): HealthPermissionState {
        val status = HealthConnectClient.getSdkStatus(context)
        val availability = when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }

        if (availability == HealthConnectAvailability.AVAILABLE) {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val state = HealthPermissionState(
                availability = availability,
                grantedPermissions = granted,
                requiredCorePermissions = requiredPermissions,
                isCoreSyncAuthorized = granted.containsAll(requiredPermissions),
                isHistoryReadSupported = false,
                isHistoryReadGranted = false,
                isBackgroundReadSupported = false,
                isBackgroundReadGranted = false
            )
            _permissionState.value = state
            return state
        } else {
            val state = HealthPermissionState(
                availability = availability,
                grantedPermissions = emptySet(),
                requiredCorePermissions = requiredPermissions,
                isCoreSyncAuthorized = false,
                isHistoryReadSupported = false,
                isHistoryReadGranted = false,
                isBackgroundReadSupported = false,
                isBackgroundReadGranted = false
            )
            _permissionState.value = state
            return state
        }
    }

    override suspend fun buildSafePermissionRequestSet(includeHistoryRead: Boolean, includeBackgroundRead: Boolean): Set<String> {
        return requiredPermissions
    }

    override suspend fun revokeAllHealthPermissions() {
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            val client = HealthConnectClient.getOrCreate(context)
            client.permissionController.revokeAllPermissions()
        }
        refreshPermissionState()
    }

    private inline fun <T> executeRead(block: (HealthConnectClient) -> T): HealthDataResult<T> {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return HealthDataResult.SdkUnavailable
        }
        val client = HealthConnectClient.getOrCreate(context)
        return try {
            HealthDataResult.Success(block(client))
        } catch (e: SecurityException) {
            HealthDataResult.PermissionDenied
        } catch (e: Exception) {
            HealthDataResult.Error(e)
        }
    }

    override suspend fun getSleepSessions(startTime: Instant, endTime: Instant): HealthDataResult<List<SleepSummary>> = executeRead { client ->
        val response = client.readRecords(
            ReadRecordsRequest(
                SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        response.records.map { record ->
            SleepSummary(
                sessionId = record.metadata.id,
                startTime = record.startTime,
                endTime = record.endTime,
                totalDuration = Duration.between(record.startTime, record.endTime),
                sourceAppPackage = record.metadata.dataOrigin.packageName
            )
        }
    }

    override suspend fun getHrvSamples(startTime: Instant, endTime: Instant): HealthDataResult<List<HrvSample>> = executeRead { client ->
        val response = client.readRecords(
            ReadRecordsRequest(
                HeartRateVariabilityRmssdRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        response.records.map { record ->
            HrvSample(
                timestamp = record.time,
                rmssdMillis = record.heartRateVariabilityMillis,
                sourceAppPackage = record.metadata.dataOrigin.packageName
            )
        }
    }

    override suspend fun getHeartRateSamples(startTime: Instant, endTime: Instant): HealthDataResult<List<HeartRateSample>> = executeRead { client ->
        val response = client.readRecords(
            ReadRecordsRequest(
                HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        response.records.flatMap { record ->
            record.samples.map { sample ->
                HeartRateSample(
                    timestamp = sample.time,
                    beatsPerMinute = sample.beatsPerMinute,
                    sourceAppPackage = record.metadata.dataOrigin.packageName
                )
            }
        }
    }

    override suspend fun getDailyActivitySummary(startTime: Instant, endTime: Instant): HealthDataResult<DailyActivitySummary> = executeRead { client ->
        val response = client.readRecords(
            ReadRecordsRequest(
                StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        val steps = response.records.sumOf { it.count }
        DailyActivitySummary(
            startTime = startTime,
            endTime = endTime,
            totalSteps = steps,
            activeCaloriesKcal = 0.0
        )
    }
}
