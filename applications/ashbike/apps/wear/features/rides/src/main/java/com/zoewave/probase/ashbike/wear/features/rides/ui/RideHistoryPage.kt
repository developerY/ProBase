package com.zoewave.probase.ashbike.wear.features.rides.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.wear.features.rides.weeklyDistance
import java.time.LocalDate
import java.time.ZoneId
import com.zoewave.ashbike.wear.rides.R.string as RidesR
import com.zoewave.probase.ashbike.wear.features.rides.RidesEvent

@Composable
fun RideHistoryPage(
    rides: List<BikeRide>,
    units: UnitSystem,
    onEvent: (RidesEvent) -> Unit,
    onWeeklyClick: () -> Unit,
    onWeatherClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // ScalingLazyColumn is the standard scrolling list for Wear OS
    ScalingLazyColumn(
        modifier = modifier.fillMaxSize(),
        // Adds padding so the top/bottom items don't get cut off by the round screen
        contentPadding = PaddingValues(
            top = 32.dp,
            bottom = 32.dp,
            start = 8.dp,
            end = 8.dp
        )
    ) {
        item {
            ToolChip(
                label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_weather_label),
                detail = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_pre_ride_conditions),
                icon = Icons.Default.WbSunny,
                onClick = onWeatherClick
            )
        }
        if (rides.isEmpty()) {
            item {
                Text(
                    text = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_no_recent_rides),
                    modifier = Modifier.padding(bottom = 8.dp),
                    color = Color.Gray
                )
            }
        } else {
            item {
                val week = remember(rides) {
                    weeklyDistance(rides, LocalDate.now(), ZoneId.systemDefault()).sumOf { it.meters.toDouble() }
                }
                ToolChip(
                    label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_last_seven_days),
                    detail = stringResource(
                        RidesR.applications_ashbike_apps_wear_features_rides_value_with_unit,
                        units.distance(week.toFloat()),
                        units.distanceLabel
                    ),
                    icon = Icons.Default.BarChart,
                    onClick = onWeeklyClick
                )
            }
            item {
                Text(
                    text = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_recent_rides),
                    style = MaterialTheme.typography.title3,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            items(rides, key = { it.rideId }) { ride ->
                RideHistoryCard(
                    ride = ride,
                    units = units,
                    onEvent = onEvent, // Pass the single dispatcher down
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolChip(label: String, detail: String, icon: ImageVector, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        colors = ChipDefaults.secondaryChipColors(),
        label = { Text(label) },
        secondaryLabel = { Text(detail) },
        icon = { Icon(imageVector = icon, contentDescription = null) },
        modifier = Modifier.fillMaxWidth()
    )
}
