package com.zoewave.ashbike.model.bike

import kotlin.math.roundToLong

/** How long the ride was moving, without pauses. */
val BikeRide.movingMillis: Long
    get() = movingMillis(startTime, endTime, totalDistance, averageSpeed)

/**
 * Rides store when they started and ended but not how long they were paused. The average speed
 * already leaves pauses out, so the moving time follows from it.
 */
fun movingMillis(startTime: Long, endTime: Long, distanceMeters: Float, averageKmh: Float): Long {
    val elapsed = (endTime - startTime).coerceAtLeast(0L)
    if (distanceMeters <= 0f || averageKmh <= 0f) return elapsed
    val moving = (distanceMeters.toDouble() / averageKmh * 3_600).roundToLong()
    // A smaller difference is rounding, not a pause.
    return if (elapsed - moving < 1_000L) elapsed else moving
}
