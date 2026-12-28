package com.zoewave.ashbike.model.bike

import org.junit.Assert.assertEquals
import org.junit.Test

class MovingTimeTest {
    private val minute = 60_000L

    @Test
    fun `a pause is left out`() {
        // 10 km at 20 km/h takes 30 minutes; the ride was open for an hour
        assertEquals(30 * minute, movingMillis(0, 60 * minute, 10_000f, 20f))
    }

    @Test
    fun `a ride without a pause keeps its exact time`() {
        val elapsed = 7 * minute
        val average = (1_234.5 / (elapsed / 1000.0) * 3.6).toFloat()
        assertEquals(elapsed, movingMillis(5_000, 5_000 + elapsed, 1_234.5f, average))
    }

    @Test
    fun `without distance or speed the whole ride counts`() {
        assertEquals(minute, movingMillis(0, minute, 0f, 0f))
        assertEquals(0L, movingMillis(minute, 0, 0f, 0f))
    }

    @Test
    fun `moving time never exceeds the ride`() {
        assertEquals(minute, movingMillis(0, minute, 10_000f, 1f))
    }
}
