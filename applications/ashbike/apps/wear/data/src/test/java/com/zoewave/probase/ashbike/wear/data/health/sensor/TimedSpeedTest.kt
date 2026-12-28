package com.zoewave.probase.ashbike.wear.data.health.sensor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TimedSpeedTest {
    @Test
    fun `each point in a batch gets the speed measured nearest to it`() {
        val speeds = listOf(TimedSpeed(1_000, 2f), TimedSpeed(2_000, 5f), TimedSpeed(3_000, 8f))
        assertThat(speeds.nearestTo(1_100)).isEqualTo(2f)
        assertThat(speeds.nearestTo(2_900)).isEqualTo(8f)
        assertThat(emptyList<TimedSpeed>().nearestTo(1_000)).isNull()
    }
}
