package com.zoewave.probase.goswift.data

import androidx.health.connect.client.records.NutritionRecord
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Meal logs are stored locally; Health Connect is an optional copy and extra source. */
interface NutritionRepository {
    suspend fun getNutritionRecords(startTime: Instant, endTime: Instant): List<NutritionRecord>
    suspend fun addNutritionRecord(foodName: String, calories: Double, timestamp: Instant)
    /** Health Connect export only: caffeine itself is stored by [ShotRepository]. */
    suspend fun addCaffeineRecord(amountMg: Double, sourceName: String, timestamp: Instant)
    fun observeLocalLogCount(): Flow<Int>
    suspend fun deleteAllLocalLogs()
}
