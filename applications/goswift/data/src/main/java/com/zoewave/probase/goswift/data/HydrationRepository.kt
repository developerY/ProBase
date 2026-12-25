package com.zoewave.probase.goswift.data

import androidx.health.connect.client.records.HydrationRecord
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Water logs are stored locally; Health Connect is an optional copy and extra source. */
interface HydrationRepository {
    suspend fun getHydrationRecords(startTime: Instant, endTime: Instant): List<HydrationRecord>
    suspend fun addHydrationRecord(volumeLiters: Double, timestamp: Instant)
    fun observeLocalLogCount(): Flow<Int>
    suspend fun deleteAllLocalLogs()
}
