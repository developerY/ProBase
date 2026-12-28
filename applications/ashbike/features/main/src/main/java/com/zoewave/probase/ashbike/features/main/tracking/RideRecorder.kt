package com.zoewave.probase.ashbike.features.main.tracking

import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.RideLocationEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Saves one active ride to the database while it is being recorded.
 *
 * Call from a single thread (the service's main thread). Points stay queued until their write
 * succeeds, so a failed save is retried by the next one.
 */
class RideRecorder(private val repo: BikeRideRepo) {

    private val mutex = Mutex()
    private val pending = mutableListOf<RideLocationEntity>()
    private var finished = false

    val pendingCount: Int get() = pending.size

    fun addPoint(point: RideLocationEntity) {
        pending += point
    }

    /** Writes the ride's current totals and all queued points. Does nothing after [finish]. */
    suspend fun checkpoint(ride: BikeRideEntity) = mutex.withLock {
        if (!finished) save(ride.copy(endTime = BikeRideEntity.IN_PROGRESS))
    }

    /** Writes the final totals, which makes the ride visible in history. */
    suspend fun finish(ride: BikeRideEntity) = mutex.withLock {
        save(ride)
        finished = true
    }

    private suspend fun save(ride: BikeRideEntity) {
        val batch = pending.toList()
        repo.saveRideProgress(ride, batch)
        pending.subList(0, batch.size).clear()
    }
}
