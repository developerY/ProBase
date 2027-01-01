package com.zoewave.probase.goswift.data.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.database.MealLogDao
import com.zoewave.probase.goswift.database.ShotDao
import com.zoewave.probase.goswift.database.WaterLogDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Runs on the phone: keeps one Data Layer item up to date for the watch to mirror. */
@Singleton
class PhoneSnapshotPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val shotDao: ShotDao,
    private val waterLogDao: WaterLogDao,
    private val mealLogDao: MealLogDao,
    private val preferences: PreferencesRepository
) {
    private val mutex = Mutex()

    /** Publishes now and after every change to a log or synced setting. Never returns. */
    @OptIn(FlowPreview::class)
    suspend fun publishOnChanges() {
        merge(
            shotDao.getAllShots().map { },
            waterLogDao.observeCount().map { },
            mealLogDao.observeCount().map { },
            preferences.dailyLimitMg.map { },
            preferences.halfLifeHours.map { },
            preferences.sleepThresholdMg.map { },
            preferences.hydrationTargetMl.map { },
            preferences.unitSystem.map { },
            preferences.hapticsEnabled.map { }
        ).debounce(DEBOUNCE_MILLIS).collect { publish() }
    }

    /** Play services ignores the call when nothing changed since the last publish. */
    suspend fun publish() {
        try {
            // Locked so an older snapshot can never overwrite a newer one
            mutex.withLock {
                val request = PutDataMapRequest.create(PhoneSnapshot.PATH)
                    .apply { buildSnapshot(Instant.now()).writeTo(dataMap) }
                    .asPutDataRequest()
                    .setUrgent()
                withTimeoutOrNull(PUBLISH_TIMEOUT_MILLIS) {
                    Wearable.getDataClient(context).putDataItem(request).await()
                } ?: Log.w(TAG, "Timed out publishing to the watch")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Expected on phones without Wear OS support in Play services
            Log.w(TAG, "Could not publish to the watch", e)
        }
    }

    internal suspend fun buildSnapshot(now: Instant): PhoneSnapshot {
        val shotsSince = now.minus(SHOT_WINDOW).toEpochMilli()
        val dailySince = now.minus(DAILY_LOG_WINDOW).toEpochMilli()
        val shots = shotDao.getAllShots().first()
            .filter { !it.isPlanned && it.timestamp >= shotsSince }
            .take(MAX_LOGS_PER_TYPE)
            .map { WatchLog.Caffeine(it.id, it.timestamp, it.sourceName.take(MAX_NAME_LENGTH), it.mg) }
        val water = waterLogDao.getBetween(dailySince, Long.MAX_VALUE)
            .take(MAX_LOGS_PER_TYPE)
            .map { WatchLog.Water(it.id, it.timestamp, it.volumeLiters) }
        val meals = mealLogDao.getBetween(dailySince, Long.MAX_VALUE)
            .take(MAX_LOGS_PER_TYPE)
            .map { WatchLog.Meal(it.id, it.timestamp, it.name.take(MAX_NAME_LENGTH), it.calories) }
        return PhoneSnapshot(
            logs = shots + water + meals,
            dailyLimitMg = preferences.dailyLimitMg.first(),
            halfLifeHours = preferences.halfLifeHours.first(),
            sleepThresholdMg = preferences.sleepThresholdMg.first(),
            hydrationTargetMl = preferences.hydrationTargetMl.first(),
            unitSystem = preferences.unitSystem.first(),
            hapticsEnabled = preferences.hapticsEnabled.first()
        )
    }

    private companion object {
        const val TAG = "GoSwiftSync"
        const val DEBOUNCE_MILLIS = 1_000L
        const val PUBLISH_TIMEOUT_MILLIS = 5_000L

        /** Covers 10 half-lives at the longest supported half-life (15 h), after which a dose counts as 0. */
        val SHOT_WINDOW: Duration = Duration.ofDays(7)

        /** The watch only shows today's water and meals; the extra day covers time zone changes. */
        val DAILY_LOG_WINDOW: Duration = Duration.ofDays(2)

        // Keep the item well under the Data Layer's 100 KB limit
        const val MAX_LOGS_PER_TYPE = 150
        const val MAX_NAME_LENGTH = 60
    }
}
