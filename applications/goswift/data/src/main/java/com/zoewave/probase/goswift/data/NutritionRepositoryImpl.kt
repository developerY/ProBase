package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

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
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun addNutritionRecord(foodName: String, calories: Double, timestamp: Instant) {
        if (calories <= 0.0) return
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(timestamp)
            val record = NutritionRecord(
                startTime = timestamp,
                startZoneOffset = zoneOffset,
                endTime = timestamp.plusSeconds(1),
                endZoneOffset = zoneOffset,
                name = foodName,
                energy = Energy.kilocalories(calories),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort Health Connect export
        }
    }

    override suspend fun addCaffeineRecord(amountMg: Double, sourceName: String, timestamp: Instant) {
        if (amountMg <= 0.0) return
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(timestamp)
            val record = NutritionRecord(
                startTime = timestamp,
                startZoneOffset = zoneOffset,
                endTime = timestamp.plusSeconds(1),
                endZoneOffset = zoneOffset,
                name = sourceName,
                caffeine = Mass.milligrams(amountMg),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort Health Connect dual-write when permission is granted
        }
    }
}
