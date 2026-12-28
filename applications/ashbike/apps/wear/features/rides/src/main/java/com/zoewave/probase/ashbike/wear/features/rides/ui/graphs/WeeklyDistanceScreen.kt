package com.zoewave.probase.ashbike.wear.features.rides.ui.graphs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.wear.features.rides.DayDistance
import com.zoewave.probase.ashbike.wear.features.rides.RidesUiState
import com.zoewave.probase.ashbike.wear.features.rides.RidesViewModel
import com.zoewave.probase.ashbike.wear.features.rides.weeklyDistance
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import com.zoewave.ashbike.wear.rides.R.string as RidesR

@Composable
fun WeeklyDistanceRoute(viewModel: RidesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val rides = (state as? RidesUiState.Success)?.rides ?: return
    val days = remember(rides) { weeklyDistance(rides, LocalDate.now(), ZoneId.systemDefault()) }
    WeeklyDistanceScreen(days, units)
}

@Composable
fun WeeklyDistanceScreen(days: List<DayDistance>, units: UnitSystem, modifier: Modifier = Modifier) {
    val longest = days.maxOf { it.meters }
    Column(
        modifier = modifier.fillMaxSize().background(Color.Black).padding(horizontal = 30.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_last_seven_days),
            style = MaterialTheme.typography.caption1,
            color = Color.Gray
        )
        Text(
            text = stringResource(
                RidesR.applications_ashbike_apps_wear_features_rides_value_with_unit,
                units.distance(days.sumOf { it.meters.toDouble() }.toFloat()),
                units.distanceLabel
            ),
            style = MaterialTheme.typography.title2,
            color = Color(0xFF64B5F6)
        )
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                        // A day without a ride keeps a faint stub so the week stays readable.
                        val share = if (longest > 0f) day.meters / longest else 0f
                        Box(
                            Modifier.width(10.dp)
                                .fillMaxHeight(share.coerceAtLeast(0.03f))
                                .background(
                                    if (day.meters > 0f) Color(0xFF64B5F6) else Color.DarkGray,
                                    RoundedCornerShape(4.dp)
                                )
                        )
                    }
                    Text(
                        text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.caption3,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
fun WeeklyDistanceScreenPreview() {
    val today = LocalDate.of(2026, 12, 27)
    val meters = listOf(0f, 12_400f, 8_100f, 0f, 22_000f, 5_300f, 15_800f)
    WeeklyDistanceScreen(
        days = meters.mapIndexed { i, m -> DayDistance(today.minusDays(6L - i), m) },
        units = UnitSystem.METRIC
    )
}
