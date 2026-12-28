package com.zoewave.probase.ashbike.wear.features.rides.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import com.zoewave.ashbike.model.bike.BikeRide
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.ashbike.model.bike.movingMillis
import com.zoewave.ashbike.wear.rides.R.string as RidesR
import com.zoewave.probase.ashbike.wear.features.rides.RidesEvent
import com.zoewave.probase.ashbike.wear.features.rides.RidesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==========================================
// 1. The Route (Traffic Controller & Reactive State)
// ==========================================
@Composable
fun RideDetailRoute(
    rideId: String,
    viewModel: RidesViewModel = hiltViewModel(),
    onWearRideMapRoute: (String) -> Unit, // Navigation callback
    onElevationClick: (String) -> Unit,
    onNavigateBack: () -> Unit            // Navigation callback
) {
    // REACTIVE FIX: This Flow constantly watches the DB.
    // When the ACK arrives, this auto-updates and Compose redraws the chip!
    val ride by remember(rideId) { viewModel.getRideFlow(rideId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val units by viewModel.units.collectAsStateWithLifecycle()

    ride?.let { safeRide ->
        RideDetailPage(
            ride = safeRide,
            units = units,
            onElevationClick = { onElevationClick(safeRide.rideId) },
            onMapClick = { onWearRideMapRoute(safeRide.rideId) },
            onEvent = { event ->
                // MVI FIX: The Route intercepts the event, fires it to the VM, and handles navigation
                when (event) {
                    is RidesEvent.OnDeleteClick -> {
                        viewModel.onEvent(event)
                        onNavigateBack() // Pop back to history after deleting
                    }
                    else -> viewModel.onEvent(event) // Pass sync clicks straight to the VM
                }
            }
        )
    } ?: run {
        // The ?: (Elvis operator) handles the 'else' (null) case
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator() // Much cleaner than text!
        }
    }
}

// ==========================================
// 2. The Stateless UI (Purely Data & Events)
// ==========================================
@Composable
fun RideDetailPage(
    ride: BikeRide,
    units: UnitSystem,
    onMapClick: () -> Unit, // Pure UI navigation isolated from business logic
    onElevationClick: () -> Unit,
    onEvent: (RidesEvent) -> Unit, // MVI Dispatcher
    modifier: Modifier = Modifier
) {
    var confirmDelete by remember { mutableStateOf(false) }

    // PERFORMANCE FIX: Cache these heavy formatters so they don't rebuild on scroll
    val dateFormatter = remember { SimpleDateFormat("EEEE, MMM dd", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val dateString = remember(ride.startTime) { dateFormatter.format(Date(ride.startTime)) }
    val timeString = remember(ride.startTime) { timeFormatter.format(Date(ride.startTime)) }
    val durationMins = ride.movingMillis / 60_000

    ScalingLazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp, start = 8.dp, end = 8.dp)
    ) {
        // --- Header ---
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = dateString, style = MaterialTheme.typography.titleMedium)
                Text(text = timeString, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // --- Core Stats Card ---
        item {
            TitleCard(
                onClick = onMapClick,
                title = { Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_ride_map_label)) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_dist_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_value_with_unit, units.distance(ride.totalDistance), units.distanceLabel))
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_time_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_duration_minutes_format, durationMins))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_avg_spd_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_value_with_unit, units.speed(ride.averageSpeed), units.speedLabel))
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_max_spd_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_value_with_unit, units.speed(ride.maxSpeed), units.speedLabel))
                }
            }
        }

        // --- Elevation & Environment Card ---
        item {
            TitleCard(
                onClick = onElevationClick,
                title = { Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_elevation_profile_label)) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_gain_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_gain_format, units.elevation(ride.elevationGain), units.elevationLabel))
                    MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_loss_label), value = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_loss_format, units.elevation(ride.elevationLoss), units.elevationLabel))
                }
            }
        }

        // --- Health Metrics ---
        if (ride.avgHeartRate != null || ride.caloriesBurned > 0) {
            item {
                TitleCard(
                    onClick = { /* Nothing more to show */ },
                    title = { Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_health_title)) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ride.avgHeartRate?.let { bpm ->
                            MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_avg_hr_label), value = "$bpm ${stringResource(RidesR.applications_ashbike_apps_wear_features_rides_bpm_unit)}")
                        }
                        MetricColumn(label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_cals_label), value = "${ride.caloriesBurned} ${stringResource(RidesR.applications_ashbike_apps_wear_features_rides_kcal_unit)}")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // --- Sync Action (Reactive via Flow) ---
        item {
            if (ride.isAcknowledged) {
                Chip(
                    onClick = { /* Disabled visually */ },
                    colors = ChipDefaults.secondaryChipColors(backgroundColor = Color.DarkGray),
                    icon = {
                        Icon(imageVector = Icons.Default.Check, contentDescription = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_synced_icon_description), tint = Color.Green)
                    },
                    label = { Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_synced_to_phone), color = Color.White) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Chip(
                    onClick = { onEvent(RidesEvent.OnForceSyncClick(ride)) }, // Dispatch!
                    colors = ChipDefaults.primaryChipColors(),
                    icon = {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_sync_icon_description), tint = Color(0xFF64B5F6))
                    },
                    label = { Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_tap_to_sync), color = Color.White) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }

        // --- Destructive Action ---
        item {
            // Rides cannot be restored, so deleting takes a second tap.
            Chip(
                onClick = { if (confirmDelete) onEvent(RidesEvent.OnDeleteClick(ride.rideId)) else confirmDelete = true },
                colors = ChipDefaults.primaryChipColors(backgroundColor = Color(0xFFB3261E)),
                icon = {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_delete_icon_description), tint = Color.White)
                },
                label = { Text(stringResource(if (confirmDelete) RidesR.applications_ashbike_apps_wear_features_rides_confirm_delete else RidesR.applications_ashbike_apps_wear_features_rides_delete_ride), color = Color.White) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Small helper composable for formatting the grid of stats
@Composable
private fun MetricColumn(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

// ==========================================
// 3. Previews
// ==========================================

private fun getMockRide(isAcknowledged: Boolean): BikeRide = BikeRide(
    rideId = UUID.randomUUID().toString(),
    startTime = System.currentTimeMillis() - (1000 * 60 * 45),
    endTime = System.currentTimeMillis(),
    totalDistance = 18_500f,
    averageSpeed = 24.6f,
    maxSpeed = 42.1f,
    elevationGain = 210f,
    elevationLoss = 205f,
    caloriesBurned = 520,
    avgHeartRate = 152,
    maxHeartRate = 178,
    isHealthDataSynced = false,
    isAcknowledged = isAcknowledged,
    healthConnectRecordId = null,
    weatherCondition = "Sunny",
    rideType = "Fitness",
    notes = null,
    rating = null,
    bikeId = null,
    batteryStart = 100,
    batteryEnd = 80,
    startLat = 37.3697, startLng = -122.0821,
    endLat = 37.3697, endLng = -122.0821,
    locations = emptyList()
)

@Preview(device = Devices.WEAR_OS_SMALL_ROUND, showSystemUi = true)
@Composable
fun PreviewRideDetailPage_PendingSync() {
    MaterialTheme {
        RideDetailPage(
            ride = getMockRide(isAcknowledged = false),
            units = UnitSystem.METRIC,
            onMapClick = {},
            onElevationClick = {},
            onEvent = {}
        )
    }
}

@Preview(device = Devices.WEAR_OS_SMALL_ROUND, showSystemUi = true)
@Composable
fun PreviewRideDetailPage_Acknowledged() {
    MaterialTheme {
        RideDetailPage(
            ride = getMockRide(isAcknowledged = true),
            units = UnitSystem.METRIC,
            onMapClick = {},
            onElevationClick = {},
            onEvent = {}
        )
    }
}