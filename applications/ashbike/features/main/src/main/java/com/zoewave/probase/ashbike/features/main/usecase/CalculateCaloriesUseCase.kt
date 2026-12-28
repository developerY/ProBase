package com.zoewave.probase.ashbike.features.main.usecase

/**
 * Calculates calories burned based on:
 *  - distance (km)
 *  - speed (km/h)
 *  - user weight (kg)
 * Uses a simple MET × weight × duration model.
 */

/**
 * Simple MET-based calories calculator.
 */

import android.os.SystemClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import javax.inject.Inject

class CalculateCaloriesUseCase @Inject constructor() {

    operator fun invoke(
        distanceKmFlow: Flow<Float>,
        currentSpeedKmhFlow: Flow<Float>,
        userStatsFlow: Flow<UserStats>,
        clockMs: () -> Long = { SystemClock.elapsedRealtime() }
    ): Flow<Float> = combine(
        distanceKmFlow,
        currentSpeedKmhFlow,
        userStatsFlow
    ) { distanceKm, currentSpeedKmh, userStats ->
        Triple(distanceKm, currentSpeedKmh, userStats)
    }.scan(CalorieState()) { state, (distanceKm, currentSpeedKmh, userStats) ->
        // Use elapsedRealtime (or mock clock) to prevent timezone/network sync bugs!
        state.next(distanceKm, currentSpeedKmh, userStats.weightKg, clockMs())
    }.map { state ->
        // Expose the tick delta calories burned to the service/collector
        state.tickCalories
    }
}

/**
 * The same estimate, fed one GPS point at a time.
 *
 * Uses the time of each point rather than of its arrival, so points the watch delivers in a batch
 * after minutes with the screen off still count in full.
 */
class CalorieCounter {
    private var state = CalorieState()

    /** Call when a ride starts or resumes, so the time before it is not counted. */
    fun reset() {
        state = CalorieState()
    }

    /** @return the calories burned since the previous point. */
    fun onPoint(distanceKm: Float, speedKmh: Float, weightKg: Float, timestampMs: Long): Float {
        state = state.next(distanceKm, speedKmh, weightKg, timestampMs)
        return state.tickCalories
    }
}

// lastDistanceKm tracks micro-movements tick-by-tick
private data class CalorieState(
    val lastTickMs: Long = 0L,
    val lastDistanceKm: Float = 0f,
    val tickCalories: Float = 0f
) {
    fun next(distanceKm: Float, currentSpeedKmh: Float, weightKg: Float, nowMs: Long): CalorieState {
        // 1. First tick initialization
        if (lastTickMs == 0L) {
            return CalorieState(
                lastTickMs = nowMs,
                lastDistanceKm = distanceKm,
                tickCalories = 0f
            )
        }

        val deltaMs = nowMs - lastTickMs
        val deltaDistance = distanceKm - lastDistanceKm

        // 2. Pause Guard (If Flow is paused for > 30 seconds, ignore the gap entirely)
        // We use 30 seconds to safely accommodate 10-20 second passive GPS intervals 
        // without dropping valid active tracking gaps.
        if (deltaMs > 30_000L) {
            return copy(lastTickMs = nowMs, lastDistanceKm = distanceKm, tickCalories = 0f)
        }

        // 3. THE GATEKEEPER: Ignore all math until they ride 10 meters.
        // This filters out GPS bounce while they are putting on their helmet.
        /* if (distanceKm < 0.01f) {
            return copy(lastTickMs = nowMs)
        }*/

        // 4. Stoplight Guard (If speed is 0, hold state)
        if (currentSpeedKmh <= 0f) {
            return copy(lastTickMs = nowMs, lastDistanceKm = distanceKm, tickCalories = 0f)
        }

        // 5. Phantom Speed Guard: emit nothing until distance confirms the movement, but keep the
        // elapsed time in reserve. Slow riding only adds distance every few GPS fixes.
        if (deltaDistance <= 0f) {
            return copy(
                lastDistanceKm = maxOf(distanceKm, lastDistanceKm),
                tickCalories = 0f
            )
        }

        // 6. Convert elapsed MS to Hours for this specific tick
        val deltaHours = deltaMs / 3600000f

        // 7. Expanded Aerodynamic MET Curve (Caps at 80 km/h)
        val met = when {
            currentSpeedKmh < 16f -> 4.0f   // Leisurely / Warmup (~10 mph)
            currentSpeedKmh < 19f -> 6.0f   // Light effort (~12 mph)
            currentSpeedKmh < 22f -> 8.0f   // Moderate (~14 mph)
            currentSpeedKmh < 26f -> 10.0f  // Vigorous (~16 mph)
            currentSpeedKmh < 32f -> 12.0f  // Very fast / Fast Club Ride (~20 mph)
            currentSpeedKmh < 38f -> 15.8f  // Racing pace / Cat 3/4 (~24 mph)
            currentSpeedKmh < 45f -> 19.0f  // Elite Time Trial / Breakaway (~28 mph)
            currentSpeedKmh < 55f -> 24.0f  // Pro Lead-out / Fast Descent (~34 mph)
            currentSpeedKmh < 65f -> 30.0f  // Pro Sprint (~40 mph)
            currentSpeedKmh < 75f -> 38.0f  // Motor-paced / Steep Descent (~46 mph)
            currentSpeedKmh < 80f -> 45.0f  // Extreme Mountain Descent (~50 mph)
            else -> 55.0f                   // 80+ km/h (Absolute free-fall)
        }

        // 8. Calculate calories burned JUST during this tick
        val tickCalories = met * weightKg * deltaHours

        // 9. Emit tick delta calories
        return CalorieState(
            lastTickMs = nowMs,
            lastDistanceKm = distanceKm,
            tickCalories = tickCalories
        )
    }
}
