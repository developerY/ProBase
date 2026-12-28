package com.zoewave.probase.ashbike.wear.features.rides

import com.zoewave.ashbike.model.bike.BikeRide
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DayDistance(val date: LocalDate, val meters: Float)

/** Distance ridden on each of the last seven days, oldest first, including days without a ride. */
fun weeklyDistance(rides: List<BikeRide>, today: LocalDate, zone: ZoneId): List<DayDistance> {
    val byDate = rides.groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
    return (6L downTo 0L).map { daysAgo ->
        val date = today.minusDays(daysAgo)
        DayDistance(date, byDate[date].orEmpty().sumOf { it.totalDistance.toDouble() }.toFloat())
    }
}
