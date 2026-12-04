package com.zoewave.probase.goswift.data.health

import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface HealthRepository {
    val permissionState: Flow<HealthPermissionState>
    suspend fun refreshPermissionState(): HealthPermissionState
    suspend fun buildSafePermissionRequestSet(
        includeHistoryRead: Boolean = false,
        includeBackgroundRead: Boolean = false
    ): Set<String>
    suspend fun revokeAllHealthPermissions()
    suspend fun getSleepSessions(startTime: Instant, endTime: Instant): HealthDataResult<List<SleepSummary>>
    suspend fun getHrvSamples(startTime: Instant, endTime: Instant): HealthDataResult<List<HrvSample>>
    suspend fun getHeartRateSamples(startTime: Instant, endTime: Instant): HealthDataResult<List<HeartRateSample>>
    suspend fun getDailyActivitySummary(startTime: Instant, endTime: Instant): HealthDataResult<DailyActivitySummary>
}
