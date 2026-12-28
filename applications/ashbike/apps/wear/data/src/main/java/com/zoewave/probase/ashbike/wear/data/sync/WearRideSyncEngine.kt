package com.zoewave.probase.ashbike.wear.data.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.ashbike.data.sync.RideSyncPayload
import com.zoewave.ashbike.data.sync.RideSyncProtocol
import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.RideLocationEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class WearRideSyncEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : RideSyncEngine {

    /**
     * Queues the ride for the phone. Play services delivers it when the phone is reachable, and the
     * phone answers with an acknowledgement. A failure here is not fatal: [PendingRideSync] retries.
     */
    override suspend fun syncCompletedRide(ride: BikeRideEntity, locations: List<RideLocationEntity>) {
        try {
            val request = PutDataMapRequest.create(RideSyncProtocol.RIDE_PATH + ride.rideId)
            // Long rides exceed the 100 KB limit for plain data items, so send an asset.
            val payload = RideSyncPayload.from(ride, locations).encode().toByteArray()
            request.dataMap.putAsset(RideSyncProtocol.KEY_PAYLOAD, Asset.createFromBytes(payload))
            // Makes a resend count as a change, so the phone is notified again.
            request.dataMap.putLong(RideSyncProtocol.KEY_TIMESTAMP, System.currentTimeMillis())
            Wearable.getDataClient(context).putDataItem(request.asPutDataRequest().setUrgent()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AshBikeSync", "Could not queue the ride for the phone; will retry", e)
        }
    }
}
