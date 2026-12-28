package com.zoewave.probase.ashbike.features.main.tracking

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RideClockTest {
    private val clock = RideClock().apply { start(1_000) }

    @Test
    fun `pauses are left out of the ride time`() {
        clock.pause(11_000)
        assertThat(clock.activeMillis(50_000)).isEqualTo(10_000)
        clock.resume(61_000)
        assertThat(clock.activeMillis(66_000)).isEqualTo(15_000)
        clock.pause(66_000)
        clock.resume(70_000)
        assertThat(clock.activeMillis(71_000)).isEqualTo(16_000)
    }

    @Test
    fun `repeated pause and resume change nothing`() {
        clock.resume(5_000)
        clock.pause(11_000)
        clock.pause(20_000)
        assertThat(clock.activeMillis(30_000)).isEqualTo(10_000)
    }

    @Test
    fun `times from a late batch never make the ride time negative`() {
        clock.pause(0)
        assertThat(clock.activeMillis(5_000)).isEqualTo(0)
        clock.resume(500)
        assertThat(clock.activeMillis(5_000)).isEqualTo(4_000)
    }

    @Test
    fun `a new ride forgets the last one`() {
        clock.pause(11_000)
        clock.start(100_000)
        assertThat(clock.isPaused).isFalse()
        assertThat(clock.activeMillis(103_000)).isEqualTo(3_000)
    }
}
