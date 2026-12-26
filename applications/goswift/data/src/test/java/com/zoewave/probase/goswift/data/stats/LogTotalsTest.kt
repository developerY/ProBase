package com.zoewave.probase.goswift.data.stats

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class LogTotalsTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private val today = LocalDate.of(2026, 12, 25)
    private val logs = listOf(
        LogAmount(Instant.parse("2026-12-25T16:10:00Z"), 63.0), // 8:10 AM on the 25th
        LogAmount(Instant.parse("2026-12-25T16:50:00Z"), 35.0), // 8:50 AM on the 25th
        LogAmount(Instant.parse("2026-12-25T07:30:00Z"), 95.0), // 11:30 PM on the 24th
        LogAmount(Instant.parse("2026-12-18T20:00:00Z"), 500.0) // before the 7-day window
    )

    @Test
    fun `daily totals use local dates, keep empty days and drop older logs`() {
        val totals = dailyTotals(logs, today, zone)

        assertThat(totals.map { it.date }).containsExactlyElementsIn((6L downTo 0L).map(today::minusDays)).inOrder()
        assertThat(totals.map { it.total }).containsExactly(0.0, 0.0, 0.0, 0.0, 0.0, 95.0, 98.0).inOrder()
    }

    @Test
    fun `hourly totals only count the chosen local day`() {
        val totals = hourlyTotals(logs, today, zone)

        assertThat(totals).hasSize(24)
        assertThat(totals[8]).isEqualTo(98.0)
        assertThat(totals.sum()).isEqualTo(98.0)
    }
}
