package com.zoewave.probase.goswift.data

import androidx.health.connect.client.records.HydrationRecord
import com.zoewave.probase.goswift.data.sync.WatchLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Water logs are stored locally; Health Connect is an optional copy and extra source. */
interface HydrationRepository {
    suspend fun getHydrationRecords(startTime: Instant, endTime: Instant): List<HydrationRecord>
    suspend fun addHydrationRecord(volumeLiters: Double, timestamp: Instant)
    /** Saves a log made on the watch, keeping its id so repeated delivery cannot duplicate it. */
    suspend fun importWatchLog(log: WatchLog.Water)
    fun observeLocalLogCount(): Flow<Int>
    suspend fun deleteAllLocalLogs()
}
