package com.zoewave.probase.ashbike.features.main.tracking

import com.zoewave.ashbike.model.bike.LocationPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Turns raw GPS fixes into distance, climb and speed.
 *
 * Distance is measured from an anchor that only moves when a segment is counted. Short hops
 * therefore add up at low speed instead of being discarded one by one.
 *
 * Not thread-safe: call from a single thread.
 */
class RideDistanceTracker {

    /** What a single fix contributed. [accepted] is false when the fix was too poor to use. */
    data class Update(
        val accepted: Boolean,
        val speedMps: Float,
        val distanceMeters: Float = 0f,
        val climbMeters: Double = 0.0,
        val descentMeters: Double = 0.0
    )

    private var anchor: LocationPoint? = null
    private var anchorAltitude: Float? = null
    private var lastSpeedMps = 0f

    /** Forgets the previous position, so a new ride never measures from where the last one ended. */
    fun reset() {
        anchor = null
        anchorAltitude = null
        lastSpeedMps = 0f
    }

    /**
     * @param isPaused the caller ignores distance for now. The anchor then stays recent, because
     * without a reported speed, speed is measured from the anchor, and a minutes-old one would
     * hide that the rider has set off.
     */
    fun onFix(rawFix: LocationPoint, isPaused: Boolean = false): Update {
        // One NaN would spread into every total, and SQLite refuses to store it.
        val fix = rawFix.copy(
            altitude = rawFix.altitude?.takeIf { it.isFinite() },
            speed = rawFix.speed?.takeIf { it.isFinite() }
        )
        val accuracy = fix.accuracy
        if (accuracy != null && accuracy > MAX_ACCURACY_METERS) return rejected()

        val from = anchor
        if (from == null) {
            anchor = fix
            anchorAltitude = fix.altitude
            lastSpeedMps = fix.speed ?: 0f
            return Update(accepted = true, speedMps = lastSpeedMps)
        }

        val seconds = (fix.timestamp - from.timestamp) / 1000f
        if (seconds <= 0f) return rejected()

        val distance = distanceMeters(from, fix)
        if (distance / seconds > MAX_PLAUSIBLE_SPEED_MPS) return rejected()

        val speed = fix.speed ?: when {
            distance >= MIN_SEGMENT_METERS -> distance / seconds
            // Too close to the anchor to measure yet: hold the last speed until it is clearly a stop.
            seconds < MIN_SEGMENT_METERS / STATIONARY_SPEED_MPS -> lastSpeedMps
            else -> 0f
        }
        lastSpeedMps = speed

        if (speed <= STATIONARY_SPEED_MPS || distance < MIN_SEGMENT_METERS) {
            if (isPaused && seconds >= PAUSED_ANCHOR_SECONDS) anchor = fix
            return Update(accepted = true, speedMps = speed)
        }

        anchor = fix
        val altitudeChange = altitudeChange(fix.altitude)
        return Update(
            accepted = true,
            speedMps = speed,
            distanceMeters = distance,
            climbMeters = altitudeChange.coerceAtLeast(0.0),
            descentMeters = (-altitudeChange).coerceAtLeast(0.0)
        )
    }

    private fun rejected() = Update(accepted = false, speedMps = lastSpeedMps)

    /** GPS altitude is noisy, so only changes larger than [MIN_ALTITUDE_CHANGE_METERS] count. */
    private fun altitudeChange(altitude: Float?): Double {
        if (altitude == null) return 0.0
        val previous = anchorAltitude
        if (previous == null) {
            anchorAltitude = altitude
            return 0.0
        }
        val change = altitude - previous
        if (abs(change) < MIN_ALTITUDE_CHANGE_METERS) return 0.0
        anchorAltitude = altitude
        return change.toDouble()
    }

    companion object {
        const val MAX_ACCURACY_METERS = 30f
        const val MIN_SEGMENT_METERS = 5f
        const val STATIONARY_SPEED_MPS = 0.5f
        const val MIN_ALTITUDE_CHANGE_METERS = 5f
        const val PAUSED_ANCHOR_SECONDS = 10f

        /** 180 km/h. Anything faster is a GPS jump, not a bicycle. */
        const val MAX_PLAUSIBLE_SPEED_MPS = 50f

        private const val WGS84_RADIUS_METERS = 6_378_137.0
        private const val WGS84_E2 = 0.00669437999014

        /** Local WGS84 approximation; accurate for the short gaps between consecutive fixes. */
        internal fun distanceMeters(a: LocationPoint, b: LocationPoint): Float {
            val latitude = Math.toRadians((a.latitude + b.latitude) / 2)
            val w = 1 - WGS84_E2 * sin(latitude).pow(2)
            val meridianRadius = WGS84_RADIUS_METERS * (1 - WGS84_E2) / (w * sqrt(w))
            val normalRadius = WGS84_RADIUS_METERS / sqrt(w)
            var deltaLongitude = Math.toRadians(b.longitude - a.longitude)
            if (deltaLongitude > PI) deltaLongitude -= 2 * PI
            if (deltaLongitude < -PI) deltaLongitude += 2 * PI
            return hypot(
                Math.toRadians(b.latitude - a.latitude) * meridianRadius,
                deltaLongitude * normalRadius * cos(latitude)
            ).toFloat()
        }
    }
}
