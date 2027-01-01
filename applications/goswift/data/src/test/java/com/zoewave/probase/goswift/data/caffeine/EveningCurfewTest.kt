package com.zoewave.probase.goswift.data.caffeine

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class EveningCurfewTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private val engine = DeterministicCaffeineDecayEngine()
    private val config = PharmacokineticConfig() // 5 h half-life, 50 mg threshold

    private fun at(time: String): Instant = LocalDateTime.parse("2026-12-30T$time").atZone(zone).toInstant()
    private fun drink(id: String, time: String, mg: Double, planned: Boolean = false) =
        CaffeineIntakeRecord(id, at(time), mg, id, planned)
    private fun check(drink: CaffeineIntakeRecord, vararg others: CaffeineIntakeRecord) =
        EveningCurfew.mgOverThreshold(drink, others.toList() + drink, config, zone, engine)

    @Test
    fun `an early drink passes and the same drink in the evening does not`() {
        assertThat(check(drink("a", "08:00", 100.0))).isNull()
        assertThat(check(drink("a", "17:00", 101.0))).isWithin(0.1).of(50.5)
    }

    @Test
    fun `the drink that crosses the threshold is marked, not the ones before it`() {
        val noon = drink("noon", "12:00", 160.0) // 40 mg left at 10 PM
        val later = drink("later", "17:00", 40.0) // adds 20 mg
        assertThat(check(noon, later)).isNull()
        assertThat(check(later, noon)).isWithin(0.1).of(60.0)
    }

    @Test
    fun `a drink after the curfew starts counts in full`() {
        assertThat(check(drink("a", "23:00", 63.0))).isWithin(0.1).of(63.0)
        assertThat(check(drink("a", "23:00", 20.0))).isNull()
    }

    @Test
    fun `planned drinks are marked but never count against logged ones`() {
        val planned = drink("planned", "19:00", 95.0, planned = true)
        assertThat(check(planned)).isNotNull()
        assertThat(check(drink("logged", "20:00", 40.0), planned)).isNull()
    }

    @Test
    fun `a tiny drink is only marked when it is the one that crosses the threshold`() {
        val big = drink("big", "17:00", 200.0) // 100 mg left at 10 PM
        assertThat(check(drink("tiny", "18:00", 1.0), big)).isNull()
        assertThat(check(drink("coffee", "18:00", 95.0), big)).isNotNull()

        val nearly = drink("nearly", "17:00", 98.0) // 49 mg left at 10 PM
        assertThat(check(drink("tiny", "21:00", 3.0), nearly)).isWithin(0.1).of(51.6)
    }
}
