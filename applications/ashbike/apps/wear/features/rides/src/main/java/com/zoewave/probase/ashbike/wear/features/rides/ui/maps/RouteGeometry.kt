package com.zoewave.probase.ashbike.wear.features.rides.ui.maps

import com.zoewave.ashbike.model.bike.LocationPoint
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max

private const val METERS_PER_DEGREE = 111_320.0

/** A route in metres from its north-west corner, so both axes have the same scale. */
data class RoutePlot(
    val points: List<Point>,
    val widthMeters: Double,
    val heightMeters: Double,
    /** Speed of each segment from slowest (0) to fastest (1); one fewer than [points]. */
    val relativeSpeeds: List<Float>
) {
    data class Point(val x: Double, val y: Double)

    companion object {
        /** More segments than this are not visible on a watch. */
        const val MAX_POINTS = 400

        fun from(route: List<LocationPoint>): RoutePlot? {
            if (route.size < 2) return null
            val points = route.thinnedTo(MAX_POINTS)

            val north = points.maxOf { it.latitude }
            val west = points.minOf { it.longitude }
            val middle = Math.toRadians((north + points.minOf { it.latitude }) / 2)
            val plotted = points.map {
                Point(
                    x = (it.longitude - west) * METERS_PER_DEGREE * cos(middle),
                    y = (north - it.latitude) * METERS_PER_DEGREE
                )
            }

            val speeds = plotted.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }
                .mapIndexed { i, meters ->
                    val seconds = (points[i + 1].timestamp - points[i].timestamp) / 1000.0
                    if (seconds > 0) meters / seconds else 0.0
                }
            val slowest = speeds.min()
            val range = speeds.max() - slowest
            return RoutePlot(
                points = plotted,
                widthMeters = plotted.maxOf { it.x },
                heightMeters = plotted.maxOf { it.y },
                relativeSpeeds = speeds.map { if (range > 0) ((it - slowest) / range).toFloat() else 1f }
            )
        }
    }

    /** Pixels per metre that fit the route in the given area. Tiny routes are not blown up. */
    fun scaleToFit(widthPx: Float, heightPx: Float): Float =
        minOf(widthPx / max(widthMeters, 50.0), heightPx / max(heightMeters, 50.0)).toFloat()
}

/** Keeps the first and last items and spreads the rest evenly. */
internal fun <T> List<T>.thinnedTo(limit: Int): List<T> {
    if (size <= limit) return this
    return List(limit) { i -> this[(i.toLong() * lastIndex / (limit - 1)).toInt()] }
}

/** The largest 1, 2 or 5 times a power of ten that does not exceed [limit]. */
internal fun roundScale(limit: Float): Float {
    if (limit <= 0f) return 0f
    var power = 1f
    while (power * 10 <= limit) power *= 10
    while (power > limit) power /= 10
    return when {
        power * 5 <= limit -> power * 5
        power * 2 <= limit -> power * 2
        else -> power
    }
}
