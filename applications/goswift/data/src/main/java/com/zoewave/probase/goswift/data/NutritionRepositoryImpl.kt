package com.zoewave.probase.goswift.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import com.zoewave.probase.goswift.data.health.isCopyOfLocalLog
import com.zoewave.probase.goswift.data.sync.WatchLog
import com.zoewave.probase.goswift.data.sync.WatchLogSender
import com.zoewave.probase.goswift.database.MealLogDao
import com.zoewave.probase.goswift.database.MealLogEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.util.Optional
import java.util.UUID
import javax.inject.Inject
import kotlin.jvm.optionals.getOrNull

class NutritionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mealLogDao: MealLogDao,
    private val watchLogSender: Optional<WatchLogSender>
) : NutritionRepository {
    override suspend fun getNutritionRecords(startTime: Instant, endTime: Instant): List<NutritionRecord> {
        val local = mealLogDao.getBetween(startTime.toEpochMilli(), endTime.toEpochMilli())
            .map { it.asNutritionRecord() }
        val external = readHealthConnectRecords(startTime, endTime)
            .filterNot { it.metadata.isCopyOfLocalLog(context.packageName) }
        return local + external
    }

    private suspend fun readHealthConnectRecords(startTime: Instant, endTime: Instant): List<NutritionRecord> {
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
        val log = save(UUID.randomUUID().toString(), foodName, calories, timestamp.toEpochMilli()) ?: return
        watchLogSender.getOrNull()?.send(WatchLog.Meal(log.id, log.timestamp, log.name, log.calories))
    }

    override suspend fun importWatchLog(log: WatchLog.Meal) {
        save(log.id, log.name, log.calories, log.timestampMillis)
    }

    private suspend fun save(id: String, name: String, calories: Double, timestampMillis: Long): MealLogEntity? {
        if (!calories.isFinite() || calories <= 0.0) return null
        val log = MealLogEntity(id, name, calories.coerceAtMost(MAX_CALORIES), timestampMillis)
        mealLogDao.insert(log)
        exportToHealthConnect(log)
        return log
    }

    override fun observeLocalLogCount(): Flow<Int> = mealLogDao.observeCount()

    override suspend fun deleteAllLocalLogs() = mealLogDao.deleteAll()

    private suspend fun exportToHealthConnect(log: MealLogEntity) {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        try {
            client.insertRecords(listOf(log.asNutritionRecord()))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort copy (e.g. permission not granted); the log is already saved locally
        }
    }

    private fun MealLogEntity.asNutritionRecord(): NutritionRecord {
        val start = Instant.ofEpochMilli(timestamp)
        val zoneOffset = ZoneId.systemDefault().rules.getOffset(start)
        return NutritionRecord(
            startTime = start,
            startZoneOffset = zoneOffset,
            endTime = start.plusSeconds(1),
            endZoneOffset = zoneOffset,
            name = name,
            energy = Energy.kilocalories(calories),
            metadata = Metadata.manualEntry(clientRecordId = id)
        )
    }

    override suspend fun addCaffeineRecord(
        amountMg: Double,
        sourceName: String,
        timestamp: Instant,
        clientRecordId: String?
    ) {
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
                metadata = clientRecordId?.let { Metadata.manualEntry(clientRecordId = it) }
                    ?: Metadata.manualEntry()
            )
            client.insertRecords(listOf(record))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort Health Connect dual-write when permission is granted
        }
    }

    private companion object {
        /** Upper bound accepted by Health Connect's NutritionRecord energy. */
        const val MAX_CALORIES = 100_000.0
    }
}
