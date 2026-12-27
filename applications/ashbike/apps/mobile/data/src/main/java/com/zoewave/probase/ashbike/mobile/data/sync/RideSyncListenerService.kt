package com.zoewave.probase.ashbike.mobile.data.sync

import android.util.Log
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.zoewave.ashbike.data.sync.RideSyncProtocol
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Receives finished rides from the watch, saves them, and tells the watch they are safe. */
@AndroidEntryPoint
class RideSyncListenerService : WearableListenerService() {

    @Inject lateinit var saveWatchRide: SaveWatchRideUseCase

    /**
     * Called on a background thread. Play services may destroy this service as soon as it returns,
     * so the work is finished here rather than in a coroutine that would be cancelled.
     */
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            if (event.dataItem.uri.path?.startsWith(RideSyncProtocol.RIDE_PATH) != true) continue

            val asset = DataMapItem.fromDataItem(event.dataItem).dataMap.getAsset(RideSyncProtocol.KEY_PAYLOAD)
            if (asset == null) {
                Log.e(TAG, "Ride from the watch has no payload. Is the watch app up to date?")
                continue
            }
            runBlocking {
                try {
                    // Only a saved ride is acknowledged. The watch keeps and resends the others.
                    acknowledge(saveWatchRide(readText(asset)))
                } catch (e: Exception) {
                    Log.e(TAG, "Could not save a ride from the watch", e)
                }
            }
        }
    }

    private suspend fun readText(asset: Asset): String =
        Wearable.getDataClient(this).getFdForAsset(asset).await().inputStream
            .bufferedReader().use { it.readText() }

    private suspend fun acknowledge(rideId: String) {
        val request = PutDataMapRequest.create(RideSyncProtocol.ACK_PATH + rideId)
        // Makes a repeated acknowledgement count as a change, so the watch is notified again.
        request.dataMap.putLong(RideSyncProtocol.KEY_TIMESTAMP, System.currentTimeMillis())
        Wearable.getDataClient(this).putDataItem(request.asPutDataRequest().setUrgent()).await()
    }

    private companion object {
        const val TAG = "AshBikeSync"
    }
}
