package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.Instant

class DeterministicCaffeineDecayEngineTest {
    
    private val engine = DeterministicCaffeineDecayEngine()

    @Test
    fun `decay at 0h is full amount`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val remaining = engine.calculateRemainingMg(listOf(shot), Instant.EPOCH)
        assertThat(remaining).isEqualTo(100.0)
    }

    @Test
    fun `decay at exactly 1 half-life is 50 percent`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val config = PharmacokineticConfig(halfLife = Duration.ofHours(5))
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(5))
        
        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(50.0)
    }

    @Test
    fun `decay after 10 half-lives drops to zero`() {
        val shot = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee")
        val config = PharmacokineticConfig(halfLife = Duration.ofHours(5))
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(51)) // >10 half lives
        
        val remaining = engine.calculateRemainingMg(listOf(shot), evalTime, config)
        assertThat(remaining).isEqualTo(0.0)
    }

    @Test
    fun `superposition of overlapping doses`() {
        val shot1 = CaffeineIntakeRecord("1", Instant.EPOCH, 100.0, "Coffee") // 5h passed -> 50mg
        val shot2 = CaffeineIntakeRecord("2", Instant.EPOCH.plus(Duration.ofHours(5)), 100.0, "Coffee") // 0h passed -> 100mg
        
        val config = PharmacokineticConfig(halfLife = Duration.ofHours(5))
        val evalTime = Instant.EPOCH.plus(Duration.ofHours(5))
        
        val remaining = engine.calculateRemainingMg(listOf(shot1, shot2), evalTime, config)
        assertThat(remaining).isWithin(0.01).of(150.0)
    }
}
