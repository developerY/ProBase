package com.zoewave.probase.goswift.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectRepositoryImpl(
    private val context: Context,
    private val clock: Clock
) : HealthRepository {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, Clock.systemUTC())

    internal val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class)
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

        val state = if (availability == HealthConnectAvailability.AVAILABLE) {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = try {
                client.permissionController.getGrantedPermissions()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                emptySet()
            }
            HealthPermissionState(
                availability = availability,
                grantedPermissions = granted,
                requiredCorePermissions = requiredPermissions,
                isCoreSyncAuthorized = granted.containsAll(requiredPermissions),
                isHistoryReadSupported = false,
                isHistoryReadGranted = false,
                isBackgroundReadSupported = false,
                isBackgroundReadGranted = false
            )
        } else {
            HealthPermissionState(
                availability = availability,
                grantedPermissions = emptySet(),
                requiredCorePermissions = requiredPermissions,
                isCoreSyncAuthorized = false,
                isHistoryReadSupported = false,
                isHistoryReadGranted = false,
                isBackgroundReadSupported = false,
                isBackgroundReadGranted = false
            )
        }
        _permissionState.value = state
        return state
    }

    override suspend fun buildSafePermissionRequestSet(
        includeHistoryRead: Boolean,
        includeBackgroundRead: Boolean
    ): Set<String> {
        return requiredPermissions
    }

    override suspend fun revokeAllHealthPermissions() {
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            val client = HealthConnectClient.getOrCreate(context)
            try {
                client.permissionController.revokeAllPermissions()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore if already revoked or unavailable
            }
        }
        refreshPermissionState()
    }

    internal fun resolveSafeWindow(
        startTime: Instant,
        endTime: Instant,
        isHistoryReadGranted: Boolean = _permissionState.value.isHistoryReadGranted
    ): Pair<Instant, Boolean> {
        val thirtyDaysAgo = clock.instant().minus(Duration.ofDays(29).plusHours(23))
        return if (!isHistoryReadGranted && startTime.isBefore(thirtyDaysAgo)) {
            val clampedStart = if (thirtyDaysAgo.isAfter(endTime)) endTime else thirtyDaysAgo
            clampedStart to true
        } else {
            startTime to false
        }
    }

    private suspend fun <T> executeClampedRead(
        startTime: Instant,
        endTime: Instant,
        block: suspend (HealthConnectClient, Instant, Instant) -> T
    ): HealthDataResult<T> {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return HealthDataResult.SdkUnavailable
        }
        val (safeStart, isClamped) = resolveSafeWindow(startTime, endTime)
        val client = HealthConnectClient.getOrCreate(context)
        return try {
            val data = block(client, safeStart, endTime)
            HealthDataResult.Success(data, isClampedTo30Days = isClamped)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: SecurityException) {
            HealthDataResult.PermissionDenied
        } catch (e: Exception) {
            HealthDataResult.Error(e)
        }
    }

    override suspend fun getSleepSessions(
        startTime: Instant,
        endTime: Instant
    ): HealthDataResult<List<SleepSummary>> = executeClampedRead(startTime, endTime) { client, safeStart, safeEnd ->
        val response = client.readRecords(
            ReadRecordsRequest(
                SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(safeStart, safeEnd)
            )
        )
        response.records.map { record ->
            val stagesMap = mutableMapOf<SleepStageType, Duration>()
            for (stage in record.stages) {
                val stageType = when (stage.stage) {
                    SleepSessionRecord.STAGE_TYPE_AWAKE,
                    SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
                    SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStageType.AWAKE
                    SleepSessionRecord.STAGE_TYPE_LIGHT,
                    SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStageType.LIGHT
                    SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStageType.DEEP
                    SleepSessionRecord.STAGE_TYPE_REM -> SleepStageType.REM
                    else -> SleepStageType.UNKNOWN
                }
                val duration = Duration.between(stage.startTime, stage.endTime)
                stagesMap[stageType] = (stagesMap[stageType] ?: Duration.ZERO).plus(duration)
            }
            SleepSummary(
                sessionId = record.metadata.id,
                startTime = record.startTime,
                endTime = record.endTime,
                totalDuration = Duration.between(record.startTime, record.endTime),
                stagesSummary = stagesMap,
                sourceAppPackage = record.metadata.dataOrigin.packageName
            )
        }
    }

    override suspend fun getHrvSamples(
        startTime: Instant,
        endTime: Instant
    ): HealthDataResult<List<HrvSample>> = executeClampedRead(startTime, endTime) { client, safeStart, safeEnd ->
        val response = client.readRecords(
            ReadRecordsRequest(
                HeartRateVariabilityRmssdRecord::class,
                timeRangeFilter = TimeRangeFilter.between(safeStart, safeEnd)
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

    override suspend fun getHeartRateSamples(
        startTime: Instant,
        endTime: Instant
    ): HealthDataResult<List<HeartRateSample>> = executeClampedRead(startTime, endTime) { client, safeStart, safeEnd ->
        val response = client.readRecords(
            ReadRecordsRequest(
                HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(safeStart, safeEnd)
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

    override suspend fun getDailyActivitySummary(
        startTime: Instant,
        endTime: Instant
    ): HealthDataResult<DailyActivitySummary> = executeClampedRead(startTime, endTime) { client, safeStart, safeEnd ->
        val response = client.readRecords(
            ReadRecordsRequest(
                StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(safeStart, safeEnd)
            )
        )
        val steps = response.records.sumOf { it.count }
        DailyActivitySummary(
            startTime = safeStart,
            endTime = safeEnd,
            totalSteps = steps,
            activeCaloriesKcal = 0.0
        )
    }
}
