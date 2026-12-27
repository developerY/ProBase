package com.zoewave.probase.ashbike.features.main.usecase

import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.probase.ashbike.database.BikeRideRepo
import javax.inject.Inject

/** Finalizes rides that were cut short by a crash, a process kill or a dead battery. */
class RecoverInterruptedRidesUseCase @Inject constructor(
    private val repo: BikeRideRepo,
    private val syncEngine: RideSyncEngine
) {
    /** Only touches rides started before [startedBefore], so a ride being recorded now is safe. */
    suspend operator fun invoke(startedBefore: Long) {
        repo.getInterruptedRides(startedBefore).forEach { interrupted ->
            val ride = interrupted.bikeRideEnt
            val points = interrupted.locations.sortedBy { it.timestamp }
            if (points.isEmpty()) {
                repo.deleteById(ride.rideId)
                return@forEach
            }

            val endTime = points.last().timestamp.coerceAtLeast(ride.startTime + 1)
            val seconds = (endTime - ride.startTime) / 1000.0
            val recovered = ride.copy(
                endTime = endTime,
                averageSpeed = (ride.totalDistance / seconds * 3.6).toFloat(),
                startLat = points.first().lat,
                startLng = points.first().lng,
                endLat = points.last().lat,
                endLng = points.last().lng
            )
            repo.saveRideProgress(recovered, emptyList())
            // Local row ids mean nothing on the other device, so let it generate its own.
            syncEngine.syncCompletedRide(recovered, points.map { it.copy(id = 0) })
        }
    }
}
