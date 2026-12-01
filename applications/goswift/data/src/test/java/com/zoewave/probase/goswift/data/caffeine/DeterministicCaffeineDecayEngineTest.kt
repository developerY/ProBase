package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class DeterministicCaffeineDecayEngineTest {
    
    private val engine = DeterministicCaffeineDecayEngine()
    private val config = PharmacokineticConfig(halfLife = Duration.ofHours(5), sleepThresholdMg = 50.0, negligibleCutoffMg = 1.0)

    @Test
    fun `decay at 0h is full amount`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val remaining = engine.calculateRemainingMg(listOf(shot), Instant.EPOCH)
        assertThat(remaining).isEqualTo(100.0)
    }

    @Test
    fun `decay at exactly 1 half-life is 50 percent`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(5))
        
        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(50.0)
    }

    @Test
    fun `decay after 10 half-lives drops to zero`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(51)) // >10 half lives
        
        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isEqualTo(0.0)
    }

    @Test
    fun `superposition of overlapping doses`() {
        val shot1 = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee") // 5h passed -> 50mg
        val shot2 = CaffeineIntakeRecord("2", Instant.EPOCH.plus(Duration.ofHours(5)), 100.0, "Coffee") // 0h passed -> 100mg
        
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(5))
        
        val remaining = engine.calculateRemainingMg(listOf(shot1, shot2), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(150.0)
    }

    @Test
    fun `evaluateSnapshot calculates daily totals across DST transitions (America Los_Angeles)`() {
        val tz = ZoneId.of("America/Los_Angeles")
        // Nov 1, 2026 fall back DST shift
        val shot1 = CaffeineIntakeRecord("1", Instant.parse("2026-11-01T15:00:00Z"), 100.0, "Coffee") // 7:00 AM PST (Nov 1)
        val evalTime = Instant.parse("2026-11-02T15:00:00Z") // 7:00 AM PST (Nov 2)
        // Evaluated at a time where the shot was clearly yesterday in that timezone
        val snapshot = engine.evaluateSnapshot(listOf(shot1), evalTime, tz, config)
        assertThat(snapshot.dailyConsumedMg).isEqualTo(0.0) // 100mg was yesterday
    }
    
    @Test
    fun `evaluateSnapshot remains invariant when user travels (Asia Tokyo)`() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val shot1 = CaffeineIntakeRecord("1", Instant.parse("2026-11-01T15:00:00Z"), 100.0, "Coffee") 
        val evalTime = Instant.parse("2026-11-01T18:00:00Z") // 3h later
        val tokyoSnapshot = engine.evaluateSnapshot(listOf(shot1), evalTime, tokyo, config)
        
        val la = ZoneId.of("America/Los_Angeles")
        val laSnapshot = engine.evaluateSnapshot(listOf(shot1), evalTime, la, config)
        
        assertThat(tokyoSnapshot.estimatedRemainingMg).isEqualTo(laSnapshot.estimatedRemainingMg)
    }
}
