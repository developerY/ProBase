package com.zoewave.probase.ashbike.features.main.tracking

import com.google.common.truth.Truth.assertThat
import com.zoewave.ashbike.model.bike.LocationPoint
import org.junit.Test
import java.io.File
import java.time.Instant
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class RideDistanceTrackerTest {

    private val tracker = RideDistanceTracker()

    /** A fix [north] meters north of a fixed start point. */
    private fun fix(
        north: Double,
        seconds: Double,
        speed: Float? = 3f,
        altitude: Float? = null,
        accuracy: Float? = 5f
    ) = LocationPoint(
        latitude = 40.0 + north / 111_035.0,
        longitude = -73.0,
        altitude = altitude,
        timestamp = (seconds * 1000).toLong(),
        speed = speed,
        accuracy = accuracy
    )

    private fun ride(speedMps: Double, seconds: Int, reportSpeed: Boolean = true): Float =
        (0..seconds).map {
            tracker.onFix(fix(it * speedMps, it.toDouble(), if (reportSpeed) speedMps.toFloat() else null))
        }.sumOf { it.distanceMeters.toDouble() }.toFloat()

    @Test
    fun `slow riding at one fix per second is measured`() {
        assertThat(ride(speedMps = 2.5, seconds = 600)).isWithin(15f).of(1500f) // 9 km/h
    }

    @Test
    fun `riding is measured when the device reports no speed`() {
        assertThat(ride(speedMps = 2.5, seconds = 600, reportSpeed = false)).isWithin(15f).of(1500f)
    }

    @Test
    fun `missing speed falls to zero after stopping`() {
        ride(speedMps = 5.0, seconds = 10, reportSpeed = false)
        assertThat(tracker.onFix(fix(50.0, 12.0, speed = null)).speedMps).isGreaterThan(0f)
        assertThat(tracker.onFix(fix(50.0, 25.0, speed = null)).speedMps).isEqualTo(0f)
    }

    @Test
    fun `setting off after a long pause is noticed quickly without a reported speed`() {
        ride(speedMps = 5.0, seconds = 10, reportSpeed = false) // Stops at 50 m
        for (t in 11..310) tracker.onFix(fix(50.0, t.toDouble(), speed = null), isPaused = true)

        val secondsToResume = (1..60).first {
            tracker.onFix(fix(50.0 + it * 5.0, 310.0 + it, speed = null), isPaused = true)
                .speedMps >= AutoPauseDetector.RESUME_SPEED_MPS
        }
        assertThat(secondsToResume).isAtMost(5)
    }

    @Test
    fun `GPS drift during a pause does not look like riding`() {
        val speeds = (0..300).map {
            tracker.onFix(fix((it % 5) * 1.0, it.toDouble(), speed = null), isPaused = true).speedMps
        }
        assertThat(speeds.max()).isLessThan(AutoPauseDetector.RESUME_SPEED_MPS)
    }

    /** Watches report an unknown altitude as NaN, which the database refuses to store. */
    @Test
    fun `an unknown altitude or speed does not spoil the totals`() {
        val updates = (0..20).map {
            tracker.onFix(fix(it * 5.0, it.toDouble(), speed = Float.NaN, altitude = Float.NaN))
        }
        assertThat(updates.sumOf { it.climbMeters + it.descentMeters }).isEqualTo(0.0)
        assertThat(updates.sumOf { it.distanceMeters.toDouble() }).isWithin(1.0).of(100.0)
        assertThat(updates.all { it.speedMps.isFinite() }).isTrue()
    }

    @Test
    fun `drift while stationary adds nothing`() {
        val drift = (0..120).map { tracker.onFix(fix((it % 5) * 4.0, it.toDouble(), speed = 0f)) }
        assertThat(drift.sumOf { it.distanceMeters.toDouble() }).isEqualTo(0.0)
    }

    @Test
    fun `inaccurate fixes and jumps are rejected without losing the distance between good fixes`() {
        tracker.onFix(fix(0.0, 0.0))
        assertThat(tracker.onFix(fix(80.0, 3.0, accuracy = 60f)).accepted).isFalse()
        assertThat(tracker.onFix(fix(5000.0, 6.0)).accepted).isFalse()
        assertThat(tracker.onFix(fix(30.0, 9.0)).distanceMeters).isWithin(0.2f).of(30f)
    }

    @Test
    fun `repeated and out of order fixes are ignored`() {
        tracker.onFix(fix(0.0, 10.0))
        assertThat(tracker.onFix(fix(20.0, 10.0)).accepted).isFalse()
        assertThat(tracker.onFix(fix(20.0, 9.0)).accepted).isFalse()
    }

    @Test
    fun `missing altitude and altitude noise create no climb but real hills count`() {
        val altitudes = listOf(200f, 202f, null, 199f, 201f, 210f, 220f, null, 205f)
        val updates = altitudes.mapIndexed { i, altitude ->
            tracker.onFix(fix(i * 20.0, i * 4.0, altitude = altitude))
        }
        assertThat(updates.sumOf { it.climbMeters }).isEqualTo(20.0)
        assertThat(updates.sumOf { it.descentMeters }).isEqualTo(15.0)
    }

    @Test
    fun `reset does not carry position or altitude into the next ride`() {
        tracker.onFix(fix(0.0, 0.0, altitude = 0f))
        tracker.reset()
        val first = tracker.onFix(fix(3000.0, 600.0, altitude = 250f))
        assertThat(first.distanceMeters).isEqualTo(0f)
        assertThat(first.climbMeters).isEqualTo(0.0)
    }

    @Test
    fun `replayed GPX route matches its length`() {
        val gpx = File("../../docs/actions/central_park_variable_speed.gpx").readText()
        val route = Regex("""<trkpt lat="([^"]+)" lon="([^"]+)">\s*(?:<ele>[^<]*</ele>\s*)?<time>([^<]+)</time>""")
            .findAll(gpx)
            .map { Triple(it.groupValues[1].toDouble(), it.groupValues[2].toDouble(), Instant.parse(it.groupValues[3]).epochSecond) }
            .toList()
        assertThat(route.size).isGreaterThan(5)

        var measured = 0.0
        var expected = 0.0
        route.zipWithNext { a, b ->
            expected += haversine(a.first, a.second, b.first, b.second)
            for (t in a.third until b.third) {
                val f = (t - a.third).toDouble() / (b.third - a.third)
                measured += tracker.onFix(
                    LocationPoint(
                        a.first + (b.first - a.first) * f,
                        a.second + (b.second - a.second) * f,
                        altitude = null,
                        timestamp = t * 1000
                    )
                ).distanceMeters
            }
        }
        assertThat(measured).isWithin(expected * 0.01).of(expected)
    }

    /** Independent reference, so the test does not check the tracker against its own formula. */
    private fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val a = sin(Math.toRadians(lat2 - lat1) / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(Math.toRadians(lng2 - lng1) / 2).pow(2)
        return 2 * 6_371_009.0 * asin(sqrt(a))
    }
}
