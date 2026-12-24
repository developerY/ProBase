package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.sqrt

class DeterministicCaffeineDecayEngineTest {

    private val engine = DeterministicCaffeineDecayEngine()
    private val config = PharmacokineticConfig(
        halfLife = Duration.ofHours(5),
        dailyLimitMg = 400.0,
        sleepThresholdMg = 50.0,
        negligibleCutoffMg = 1.0
    )

    @Test
    fun `decay at 0h is full amount`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val remaining = engine.calculateRemainingMg(listOf(shot), Instant.EPOCH, config)
        assertThat(remaining).isEqualTo(100.0)
    }

    @Test
    fun `decay at 2_5h (half of half-life) matches 100 divided by sqrt 2`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val evalTime = Instant.EPOCH.plus(Duration.ofMinutes(150)) // 2.5h

        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(100.0 / sqrt(2.0))
    }

    @Test
    fun `decay at exactly 1 half-life (5h) is 50 percent and 2 half-lives (10h) is 25 percent`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")

        val at5h = engine.calculateRemainingMg(listOf(shot), Instant.EPOCH.plus(Duration.ofHours(5)), config)
        val at10h = engine.calculateRemainingMg(listOf(shot), Instant.EPOCH.plus(Duration.ofHours(10)), config)

        assertThat(at5h).isWithin(0.01).of(50.0)
        assertThat(at10h).isWithin(0.01).of(25.0)
    }

    @Test
    fun `decay after 10 half-lives drops below negligible cutoff to zero`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(51))

        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isEqualTo(0.0)
    }

    @Test
    fun `superposition of overlapping doses equals sum of individual decays`() {
        val shot1 = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee") // 5h -> 50mg
        val shot2 = CaffeineIntakeRecord("2", Instant.EPOCH.plus(Duration.ofHours(5)), 100.0, "Coffee") // 0h -> 100mg
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(5))

        val remaining = engine.calculateRemainingMg(listOf(shot1, shot2), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(150.0)
    }

    @Test
    fun `evaluateSnapshot projects exact 5h sleep threshold crossing for 100mg dose`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val snapshot = engine.evaluateSnapshot(
            records = listOf(shot),
            evaluationTime = Instant.EPOCH,
            userZoneId = ZoneId.of("UTC"),
            config = config
        )

        assertThat(snapshot.estimatedSleepReadyInstant).isEqualTo(Instant.EPOCH.plus(Duration.ofHours(5)))
    }

    @Test
    fun `planned doses are excluded from past and present remainingMg and projected only in future timeline`() {
        val evalTime = Instant.parse("2026-12-23T12:00:00Z")
        val pastPlanned = CaffeineIntakeRecord(
            id = "planned-past",
            timestamp = evalTime.minus(Duration.ofHours(1)),
            amountMg = 80.0,
            sourceName = "Unconfirmed Plan",
            isPlanned = true
        )
        val futurePlanned = CaffeineIntakeRecord(
            id = "planned-future",
            timestamp = evalTime.plus(Duration.ofMinutes(30)),
            amountMg = 60.0,
            sourceName = "Upcoming Plan",
            isPlanned = true
        )

        val snapshot = engine.evaluateSnapshot(
            records = listOf(pastPlanned, futurePlanned),
            evaluationTime = evalTime,
            userZoneId = ZoneId.of("UTC"),
            config = config
        )

        assertThat(snapshot.estimatedRemainingMg).isEqualTo(0.0)
        assertThat(snapshot.dailyConsumedMg).isEqualTo(0.0)

        val atEvalPoint = snapshot.timelineSeries.first { it.timestamp == evalTime }
        assertThat(atEvalPoint.estimatedRemainingMg).isEqualTo(0.0)
        assertThat(atEvalPoint.includesPlanned).isFalse()

        val futurePoint = snapshot.timelineSeries.first { it.timestamp == evalTime.plus(Duration.ofHours(1)) }
        assertThat(futurePoint.includesPlanned).isTrue()
        assertThat(futurePoint.estimatedRemainingMg).isGreaterThan(40.0)
    }

    @Test
    fun `evaluateSnapshot calculates daily totals across fall-back and spring-forward DST transitions`() {
        val tz = ZoneId.of("America/Los_Angeles")
        // Fall-back DST: Nov 1, 2026
        val fallShot = CaffeineIntakeRecord("1", Instant.parse("2026-11-01T15:00:00Z"), 100.0, "Coffee")
        val nextDayEval = Instant.parse("2026-11-02T15:00:00Z")
        val fallSnapshot = engine.evaluateSnapshot(listOf(fallShot), nextDayEval, tz, config)
        assertThat(fallSnapshot.dailyConsumedMg).isEqualTo(0.0)

        // Spring-forward DST: Mar 8, 2026 (23-hour local day)
        val springShot = CaffeineIntakeRecord("2", Instant.parse("2026-03-08T16:00:00Z"), 120.0, "Espresso")
        val sameDaySpringEval = Instant.parse("2026-03-08T22:00:00Z")
        val springSnapshot = engine.evaluateSnapshot(listOf(springShot), sameDaySpringEval, tz, config)
        assertThat(springSnapshot.dailyConsumedMg).isEqualTo(120.0)
    }

    @Test
    fun `evaluateSnapshot remainingMg remains invariant across timezone travel`() {
        val shot = CaffeineIntakeRecord("1", Instant.parse("2026-11-01T15:00:00Z"), 100.0, "Coffee")
        val evalTime = Instant.parse("2026-11-01T18:00:00Z")

        val tokyoSnapshot = engine.evaluateSnapshot(listOf(shot), evalTime, ZoneId.of("Asia/Tokyo"), config)
        val laSnapshot = engine.evaluateSnapshot(listOf(shot), evalTime, ZoneId.of("America/Los_Angeles"), config)

        assertThat(tokyoSnapshot.estimatedRemainingMg).isEqualTo(laSnapshot.estimatedRemainingMg)
    }
}
