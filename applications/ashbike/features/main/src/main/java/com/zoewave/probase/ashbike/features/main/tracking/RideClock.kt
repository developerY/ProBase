package com.zoewave.probase.ashbike.features.main.tracking

/**
 * Measures how long a ride has been moving, leaving out pauses.
 *
 * All times must come from the same monotonic clock (`SystemClock.elapsedRealtime()`), so a time
 * zone or network time change cannot alter a ride.
 */
class RideClock {

    private var startedAt = 0L
    private var pausedAt: Long? = null
    private var pausedTotal = 0L

    val isPaused: Boolean get() = pausedAt != null

    fun start(now: Long) {
        startedAt = now
        pausedAt = null
        pausedTotal = 0L
    }

    /** [at] may lie in the past, because the watch delivers fixes in batches. */
    fun pause(at: Long) {
        if (pausedAt == null) pausedAt = at.coerceAtLeast(startedAt + pausedTotal)
    }

    fun resume(at: Long) {
        val since = pausedAt ?: return
        pausedTotal += (at - since).coerceAtLeast(0L)
        pausedAt = null
    }

    fun activeMillis(now: Long): Long =
        ((pausedAt ?: now) - startedAt - pausedTotal).coerceAtLeast(0L)
}
