package com.zoewave.probase.ashbike.features.main.tracking

import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.ashbike.features.main.tracking.AutoPauseDetector.Event
import org.junit.Test

class AutoPauseDetectorTest {
    private val detector = AutoPauseDetector()

    @Test
    fun `stopping is reported after five seconds, dated to when it began`() {
        assertThat(detector.onSpeed(5f, 0)).isEqualTo(Event.Moving)
        assertThat(detector.onSpeed(0f, 1_000)).isNull()
        assertThat(detector.onSpeed(0.4f, 5_000)).isNull()
        assertThat(detector.onSpeed(0f, 6_000)).isEqualTo(Event.Stopped(1_000))
    }

    @Test
    fun `a short stop does not count`() {
        detector.onSpeed(0f, 0)
        detector.onSpeed(3f, 4_000)
        assertThat(detector.onSpeed(0f, 6_000)).isNull()
    }

    @Test
    fun `GPS noise between the two limits is neither moving nor stopped`() {
        assertThat(detector.onSpeed(0.8f, 0)).isNull()
        assertThat(detector.onSpeed(0.8f, 60_000)).isNull()
    }
}
