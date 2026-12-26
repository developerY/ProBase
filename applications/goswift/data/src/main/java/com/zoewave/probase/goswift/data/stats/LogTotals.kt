package com.zoewave.probase.goswift.data.stats

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One logged amount, in whatever unit the caller charts (mg, mL or kcal). */
data class LogAmount(val time: Instant, val amount: Double)

data class DayTotal(val date: LocalDate, val total: Double)

/** Totals for the [days] calendar days ending [today], oldest first. Days without logs are 0. */
fun dailyTotals(logs: List<LogAmount>, today: LocalDate, zoneId: ZoneId, days: Int = 7): List<DayTotal> {
    val byDate = logs.groupBy { it.time.atZone(zoneId).toLocalDate() }
    return (days - 1 downTo 0).map { daysAgo ->
        val date = today.minusDays(daysAgo.toLong())
        DayTotal(date, byDate[date].orEmpty().sumOf { it.amount })
    }
}

/** 24 totals for [day], one per clock hour. */
fun hourlyTotals(logs: List<LogAmount>, day: LocalDate, zoneId: ZoneId): List<Double> {
    val totals = MutableList(24) { 0.0 }
    logs.forEach { log ->
        val local = log.time.atZone(zoneId)
        if (local.toLocalDate() == day) totals[local.hour] += log.amount
    }
    return totals
}
