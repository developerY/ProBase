package com.zoewave.probase.goswift.data.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.database.MealLogDao
import com.zoewave.probase.goswift.database.MealLogEntity
import com.zoewave.probase.goswift.database.ShotDao
import com.zoewave.probase.goswift.database.ShotEntity
import com.zoewave.probase.goswift.database.WaterLogDao
import com.zoewave.probase.goswift.database.WaterLogEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(name = "goswift_sync")

/** Runs on the watch: mirrors the phone's latest [PhoneSnapshot] into the watch's own storage. */
@Singleton
class PhoneSnapshotReceiver internal constructor(
    private val context: Context,
    private val shotDao: ShotDao,
    private val waterLogDao: WaterLogDao,
    private val mealLogDao: MealLogDao,
    private val preferences: PreferencesRepository,
    private val syncStore: DataStore<Preferences>
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        shotDao: ShotDao,
        waterLogDao: WaterLogDao,
        mealLogDao: MealLogDao,
        preferences: PreferencesRepository
    ) : this(context, shotDao, waterLogDao, mealLogDao, preferences, context.syncDataStore)

    private val mutex = Mutex()

    /** Reads inside the lock, so concurrent calls always finish on the newest snapshot. */
    suspend fun applyLatest() {
        try {
            mutex.withLock { readLatest()?.let { apply(it) } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not apply the phone's logs and settings", e)
        }
    }

    private suspend fun readLatest(): PhoneSnapshot? {
        val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).authority("*")
            .path(PhoneSnapshot.PATH).build()
        val buffer = Wearable.getDataClient(context).getDataItems(uri).await()
        return try {
            buffer.firstNotNullOfOrNull { PhoneSnapshot.readFrom(DataMapItem.fromDataItem(it).dataMap) }
        } finally {
            buffer.release()
        }
    }

    internal suspend fun apply(snapshot: PhoneSnapshot) {
        // Written straight to the DAOs: going through the repositories would send logs back to the phone
        snapshot.logs.forEach { log ->
            when (log) {
                is WatchLog.Caffeine -> shotDao.insertShot(
                    ShotEntity(log.id, log.amountMg, log.timestampMillis, log.sourceName)
                )
                is WatchLog.Water -> waterLogDao.insert(
                    WaterLogEntity(log.id, log.volumeLiters, log.timestampMillis)
                )
                is WatchLog.Meal -> mealLogDao.insert(
                    MealLogEntity(log.id, log.name, log.calories, log.timestampMillis)
                )
            }
        }

        // Only a log the phone once had and no longer lists was deleted there. A watch log the
        // phone has not received yet was never listed, so it is kept.
        val currentIds = snapshot.logs.mapTo(mutableSetOf()) { it.id }
        val previousIds = syncStore.data.first()[PHONE_LOG_IDS].orEmpty()
        (previousIds - currentIds).forEach { id ->
            shotDao.deleteShot(id)
            waterLogDao.delete(id)
            mealLogDao.delete(id)
        }

        preferences.setDailyLimitMg(snapshot.dailyLimitMg)
        preferences.setHalfLifeHours(snapshot.halfLifeHours)
        preferences.setSleepThresholdMg(snapshot.sleepThresholdMg)
        preferences.setHydrationTargetMl(snapshot.hydrationTargetMl)
        preferences.setUnitSystem(snapshot.unitSystem)
        preferences.setHapticsEnabled(snapshot.hapticsEnabled)

        // Last, so an interrupted run is repeated in full next time
        syncStore.edit { it[PHONE_LOG_IDS] = currentIds }
    }

    private companion object {
        const val TAG = "GoSwiftSync"
        val PHONE_LOG_IDS = stringSetPreferencesKey("phone_log_ids")
    }
}
