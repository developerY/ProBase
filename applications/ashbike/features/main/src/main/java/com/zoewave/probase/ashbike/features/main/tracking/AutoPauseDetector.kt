package com.zoewave.probase.ashbike.features.main.tracking

/**
 * Decides from speed alone when a rider has stopped and set off again.
 *
 * The resume speed is higher than the stop speed so GPS noise at a traffic light does not flip
 * between the two.
 */
class AutoPauseDetector {

    sealed interface Event {
        /** The rider has been still since [sinceMs], in the time of the fixes. */
        data class Stopped(val sinceMs: Long) : Event
        data object Moving : Event
    }

    private var stillSinceMs: Long? = null

    fun reset() {
        stillSinceMs = null
    }

    /** @return an event once the rider is clearly stopped or clearly moving, otherwise null. */
    fun onSpeed(speedMps: Float, timestampMs: Long): Event? {
        if (speedMps > STOP_SPEED_MPS) {
            stillSinceMs = null
            return if (speedMps >= RESUME_SPEED_MPS) Event.Moving else null
        }
        val since = stillSinceMs ?: timestampMs.also { stillSinceMs = it }
        return if (timestampMs - since >= STOP_AFTER_MS) Event.Stopped(since) else null
    }

    companion object {
        const val STOP_SPEED_MPS = 0.5f
        const val RESUME_SPEED_MPS = 1.2f
        const val STOP_AFTER_MS = 5_000L
    }
}
