package com.zoewave.probase.goswift.data.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.goswift.data.HydrationRepository
import com.zoewave.probase.goswift.data.NutritionRepository
import com.zoewave.probase.goswift.data.ShotRepository
import com.zoewave.probase.goswift.model.CaffeineShot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.time.Instant
import javax.inject.Inject

/** Saves logs sent by the watch into the phone's own storage. */
class WatchLogReceiver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hydrationRepository: HydrationRepository,
    private val nutritionRepository: NutritionRepository,
    private val shotRepository: ShotRepository
) {
    /** Catches up on logs that arrived while the phone app was missing or could not run. */
    suspend fun importPending() = runLogged("read pending watch logs") {
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).authority("*")
            .path(WatchLog.PATH_PREFIX).build()
        val buffer = Wearable.getDataClient(context).getDataItems(uri, DataClient.FILTER_PREFIX).await()
        val items = try {
            buffer.map { it.freeze() }
        } finally {
            buffer.release()
        }
        items.forEach { import(it) }
    }

    /** Saves [item], then removes it from the Data Layer so it is not imported again. */
    suspend fun import(item: DataItem) = runLogged("import a watch log") {
        val log = WatchLog.readFrom(DataMapItem.fromDataItem(item).dataMap) ?: return@runLogged
        save(log)
        Wearable.getDataClient(context).deleteDataItems(item.uri).await()
    }

    internal suspend fun save(log: WatchLog) = when (log) {
        is WatchLog.Water -> hydrationRepository.importWatchLog(log)
        is WatchLog.Meal -> nutritionRepository.importWatchLog(log)
        is WatchLog.Caffeine -> importCaffeine(log)
    }

    private suspend fun importCaffeine(log: WatchLog.Caffeine) {
        if (log.amountMg <= 0) return
        shotRepository.addShot(
            CaffeineShot(id = log.id, mg = log.amountMg, timestamp = log.timestampMillis, sourceName = log.sourceName)
        )
        nutritionRepository.addCaffeineRecord(
            amountMg = log.amountMg.toDouble(),
            sourceName = log.sourceName,
            timestamp = Instant.ofEpochMilli(log.timestampMillis),
            clientRecordId = log.id
        )
    }

    private suspend fun runLogged(action: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Also reached on phones without Wear OS support in Play services
            Log.w(TAG, "Could not $action", e)
        }
    }

    private companion object {
        const val TAG = "GoSwiftSync"
    }
}
