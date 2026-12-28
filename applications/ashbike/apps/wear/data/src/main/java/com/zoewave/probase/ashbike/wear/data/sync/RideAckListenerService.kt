package com.zoewave.probase.ashbike.wear.data.sync

import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.zoewave.ashbike.data.sync.RideSyncProtocol
import com.zoewave.probase.ashbike.database.BikeRideRepo
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Marks rides as synced once the phone confirms it has saved them. */
@AndroidEntryPoint
class RideAckListenerService : WearableListenerService() {

    @Inject lateinit var repo: BikeRideRepo

    /** Called on a background thread. The service may be destroyed as soon as this returns. */
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val ackUri = event.dataItem.uri
            val rideId = ackUri.path?.takeIf { it.startsWith(RideSyncProtocol.ACK_PATH) }
                ?.removePrefix(RideSyncProtocol.ACK_PATH) ?: continue

            runBlocking {
                try {
                    repo.markRideAsAcknowledged(rideId)
                } catch (e: Exception) {
                    Log.e(TAG, "Could not mark a ride as synced", e)
                    return@runBlocking
                }
                // The route has arrived, so do not leave copies of it in the Data Layer.
                val rideUri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME)
                    .path(RideSyncProtocol.RIDE_PATH + rideId).build()
                try {
                    val dataClient = Wearable.getDataClient(this@RideAckListenerService)
                    dataClient.deleteDataItems(rideUri).await()
                    dataClient.deleteDataItems(ackUri).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Could not clean up a synced ride", e)
                }
            }
        }
    }

    private companion object {
        const val TAG = "AshBikeSync"
    }
}
