package com.zoewave.probase.ashbike.mobile.data.sync

import com.zoewave.ashbike.data.sync.RideSyncPayload
import com.zoewave.probase.ashbike.database.BikeRideRepo
import javax.inject.Inject

/** Saves a ride received from the watch and returns its id, which is then safe to acknowledge. */
class SaveWatchRideUseCase @Inject constructor(private val repo: BikeRideRepo) {

    suspend operator fun invoke(payloadText: String): String {
        val payload = RideSyncPayload.decode(payloadText)
        // The watch resends until it hears back. Overwriting would drop notes added on the phone
        // and forget that the ride was already exported to Health Connect.
        if (repo.getRideById(payload.rideId) == null) {
            repo.insertRideWithLocations(payload.toRide(), payload.toLocations())
        }
        return payload.rideId
    }
}
