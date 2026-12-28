package com.zoewave.probase.ashbike.wear.data.sync

import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.probase.ashbike.database.BikeRideRepo
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Resends rides the phone has not acknowledged, such as those finished before it was set up. */
class PendingRideSync @Inject constructor(
    private val repo: BikeRideRepo,
    private val syncEngine: RideSyncEngine
) {
    suspend fun resendAll() {
        repo.getAllRides().first()
            .filterNot { it.isAcknowledged }
            .forEach { resend(it.rideId) }
    }

    suspend fun resend(rideId: String) {
        val ride = repo.getRideWithLocations(rideId).first() ?: return
        syncEngine.syncCompletedRide(ride.bikeRideEnt, ride.locations.sortedBy { it.timestamp })
    }
}
