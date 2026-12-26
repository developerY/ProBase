package com.zoewave.probase.goswift.data.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

/** Sends logs to the paired phone. Bound only in the watch app, so the phone never sends. */
fun interface WatchLogSender {
    suspend fun send(log: WatchLog)
}

@Module
@InstallIn(SingletonComponent::class)
interface WatchLogSenderModule {
    @BindsOptionalOf
    fun optionalWatchLogSender(): WatchLogSender
}

class DataLayerWatchLogSender @Inject constructor(
    @ApplicationContext private val context: Context
) : WatchLogSender {
    /** Play services stores the item, so it is still delivered if the phone is out of range now. */
    override suspend fun send(log: WatchLog) {
        val request = PutDataMapRequest.create(log.path)
            .apply { log.writeTo(dataMap) }
            .asPutDataRequest()
            .setUrgent()
        try {
            withTimeout(SEND_TIMEOUT_MILLIS) {
                Wearable.getDataClient(context).putDataItem(request).await()
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            Log.w(TAG, "Timed out queueing a log for the phone", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not queue a log for the phone", e)
        }
    }

    private companion object {
        const val TAG = "GoSwiftSync"
        const val SEND_TIMEOUT_MILLIS = 5_000L
    }
}
