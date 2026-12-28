package com.zoewave.probase.ashbike.wear.features.rides

import com.google.common.truth.Truth.assertThat
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.wear.features.rides.ui.weather.toUi
import com.zoewave.probase.core.model.weather.BikeWeatherInfo
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WeeklyDistanceTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private val today = LocalDate.of(2026, 12, 27)

    private fun ride(start: LocalDateTime, meters: Float) = mockk<BikeRide> {
        every { startTime } returns start.atZone(zone).toInstant().toEpochMilli()
        every { totalDistance } returns meters
    }

    @Test
    fun `adds rides per local day and keeps empty days`() {
        val days = weeklyDistance(
            listOf(
                ride(today.atTime(23, 30), 1_000f),
                ride(today.atTime(0, 5), 500f),
                ride(today.minusDays(6).atStartOfDay(), 2_000f),
                ride(today.minusDays(7).atTime(23, 59), 9_000f)
            ),
            today, zone
        )
        assertThat(days.map { it.meters }).containsExactly(2_000f, 0f, 0f, 0f, 0f, 0f, 1_500f).inOrder()
        assertThat(days.last().date).isEqualTo(today)
    }

    @Test
    fun `weather follows the units`() {
        val info = BikeWeatherInfo(0, 16.09344, "Clear", null, null, 20.0, null, 40)
        val imperial = info.toUi(UnitSystem.IMPERIAL)!!
        assertThat(imperial.temperature).isEqualTo(68)
        assertThat(imperial.windSpeed).isWithin(0.01f).of(10f)
        assertThat(info.toUi(UnitSystem.METRIC)!!.temperature).isEqualTo(20)
        assertThat(info.copy(temperature = null).toUi(UnitSystem.METRIC)).isNull()
    }
}
