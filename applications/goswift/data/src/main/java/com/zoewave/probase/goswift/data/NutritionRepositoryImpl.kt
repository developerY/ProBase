package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneOffset
import javax.inject.Inject
import androidx.health.connect.client.units.Energy

class NutritionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : NutritionRepository {
    override suspend fun getNutritionRecords(startTime: Instant, endTime: Instant): List<NutritionRecord> {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return emptyList()
        val client = HealthConnectClient.getOrCreate(context)
        return try {
            client.readRecords(
                ReadRecordsRequest(
                    NutritionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                )
            ).records
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun addNutritionRecord(foodName: String, calories: Double, timestamp: Instant) {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            val record = NutritionRecord(
                startTime = timestamp,
                startZoneOffset = ZoneOffset.UTC,
                endTime = timestamp.plusSeconds(1),
                endZoneOffset = ZoneOffset.UTC,
                name = foodName,
                energy = Energy.kilocalories(calories),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
        } catch (e: Exception) {
            // Do nothing
        }
    }
}
