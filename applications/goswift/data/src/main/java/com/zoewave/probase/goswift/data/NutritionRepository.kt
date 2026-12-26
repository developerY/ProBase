package com.zoewave.probase.goswift.data

import androidx.health.connect.client.records.NutritionRecord
import com.zoewave.probase.goswift.data.sync.WatchLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Meal logs are stored locally; Health Connect is an optional copy and extra source. */
interface NutritionRepository {
    suspend fun getNutritionRecords(startTime: Instant, endTime: Instant): List<NutritionRecord>
    suspend fun addNutritionRecord(foodName: String, calories: Double, timestamp: Instant)
    /**
     * Health Connect export only: caffeine itself is stored by [ShotRepository].
     * A repeated export with the same [clientRecordId] updates the record instead of duplicating it.
     */
    suspend fun addCaffeineRecord(
        amountMg: Double,
        sourceName: String,
        timestamp: Instant,
        clientRecordId: String? = null
    )
    /** Saves a log made on the watch, keeping its id so repeated delivery cannot duplicate it. */
    suspend fun importWatchLog(log: WatchLog.Meal)
    fun observeLocalLogCount(): Flow<Int>
    suspend fun deleteAllLocalLogs()
}
