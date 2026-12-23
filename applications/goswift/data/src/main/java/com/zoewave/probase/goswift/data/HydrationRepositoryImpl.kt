package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Volume
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class HydrationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : HydrationRepository {
    override suspend fun getHydrationRecords(startTime: Instant, endTime: Instant): List<HydrationRecord> {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return emptyList()
        val client = HealthConnectClient.getOrCreate(context)
        return try {
            client.readRecords(
                ReadRecordsRequest(
                    HydrationRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                )
            ).records
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun addHydrationRecord(volumeLiters: Double, timestamp: Instant) {
        if (volumeLiters <= 0.0) return
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(timestamp)
            val record = HydrationRecord(
                startTime = timestamp,
                startZoneOffset = zoneOffset,
                endTime = timestamp.plusSeconds(1),
                endZoneOffset = zoneOffset,
                volume = Volume.liters(volumeLiters),
                metadata = Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort Health Connect export; does not block local operation
        }
    }
}
