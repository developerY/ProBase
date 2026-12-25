package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Volume
import com.zoewave.probase.goswift.data.health.isCopyOfLocalLog
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import com.zoewave.probase.goswift.database.WaterLogDao
import com.zoewave.probase.goswift.database.WaterLogEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.util.Optional
import java.util.UUID
import javax.inject.Inject
import kotlin.jvm.optionals.getOrNull

class HydrationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val waterLogDao: WaterLogDao,
    private val watchLogSender: Optional<WatchLogSender>
) : HydrationRepository {
    override suspend fun getHydrationRecords(startTime: Instant, endTime: Instant): List<HydrationRecord> {
        val local = waterLogDao.getBetween(startTime.toEpochMilli(), endTime.toEpochMilli())
            .map { it.asHydrationRecord() }
        val external = readHealthConnectRecords(startTime, endTime)
            .filterNot { it.metadata.isCopyOfLocalLog(context.packageName) }
        return local + external
    }

    private suspend fun readHealthConnectRecords(startTime: Instant, endTime: Instant): List<HydrationRecord> {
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
        val log = save(UUID.randomUUID().toString(), volumeLiters, timestamp.toEpochMilli()) ?: return
        watchLogSender.getOrNull()?.send(WatchLog.Water(log.id, log.timestamp, log.volumeLiters))
    }

    override suspend fun importWatchLog(log: WatchLog.Water) {
        save(log.id, log.volumeLiters, log.timestampMillis)
    }

    private suspend fun save(id: String, volumeLiters: Double, timestampMillis: Long): WaterLogEntity? {
        if (!volumeLiters.isFinite() || volumeLiters <= 0.0) return null
        val log = WaterLogEntity(id, volumeLiters.coerceAtMost(MAX_VOLUME_LITERS), timestampMillis)
        waterLogDao.insert(log)
        exportToHealthConnect(log)
        return log
    }

    override fun observeLocalLogCount(): Flow<Int> = waterLogDao.observeCount()

    override suspend fun deleteAllLocalLogs() = waterLogDao.deleteAll()

    private suspend fun exportToHealthConnect(log: WaterLogEntity) {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            client.insertRecords(listOf(log.asHydrationRecord()))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort copy (e.g. permission not granted); the log is already saved locally
        }
    }

    private fun WaterLogEntity.asHydrationRecord(): HydrationRecord {
        val start = Instant.ofEpochMilli(timestamp)
        val zoneOffset = ZoneId.systemDefault().rules.getOffset(start)
        return HydrationRecord(
            startTime = start,
            startZoneOffset = zoneOffset,
            endTime = start.plusSeconds(1),
            endZoneOffset = zoneOffset,
            volume = Volume.liters(volumeLiters),
            metadata = Metadata.manualEntry(clientRecordId = id)
        )
    }

    private companion object {
        /** Upper bound accepted by Health Connect's HydrationRecord. */
        const val MAX_VOLUME_LITERS = 100.0
    }
}
