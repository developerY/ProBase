package com.zoewave.probase.ashbike.wear.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.wear.features.home.ui.BurningCalories
import com.zoewave.probase.ashbike.wear.features.home.ui.PulsingHeartRate
import com.zoewave.probase.ashbike.wear.features.home.ui.TappableSpeedBox
import com.zoewave.probase.ashbike.wear.features.home.ui.WearSpeedometer
import com.zoewave.ashbike.wear.home.R.string as HomeR

@Composable
fun WearHomeScreen(viewModel: WearBikeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WearHomeContent(
        uiState = uiState,
        onPrimaryAction = { viewModel.onPrimaryAction(uiState.status) },
        onStop = viewModel::onStop
    )
}

@Composable
fun WearHomeContent(
    uiState: WearBikeUiState,
    onPrimaryAction: () -> Unit,
    onStop: () -> Unit
) {
    val units = uiState.units
    val speed = units.speed(uiState.speedKmh)
    val gaugeMax = if (units == UnitSystem.METRIC) 40f else 30f
    val isMoving = uiState.status == RideStatus.Riding

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        WearSpeedometer(currentSpeed = speed, maxSpeed = gaugeMax, modifier = Modifier.fillMaxSize())

        PulsingHeartRate(
            heartRate = uiState.heartRate,
            isTracking = isMoving,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 42.dp, bottom = 48.dp)
        )
        BurningCalories(
            calories = uiState.calories,
            isTracking = isMoving,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 42.dp, bottom = 48.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            // Keeps the status line clear of the number at the top of the gauge.
            modifier = Modifier.fillMaxSize().padding(top = 18.dp)
        ) {
            StatusLine(uiState)
            val distance = stringResource(
                HomeR.applications_ashbike_apps_wear_features_home_distance_format,
                units.distance(uiState.distanceMeters),
                units.distanceLabel
            )
            Text(
                text = if (uiState.status == RideStatus.Paused) "${uiState.duration} · $distance" else distance,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            TappableSpeedBox(
                currentSpeed = speed,
                maxSpeed = gaugeMax,
                status = uiState.status,
                onClick = onPrimaryAction
            )
            Text(
                // The stop button takes this place while paused.
                text = if (uiState.status == RideStatus.Paused) "" else units.speedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.LightGray
            )
        }

        // Ending a ride takes two taps, pause then stop, so a bump cannot end it.
        if (uiState.status == RideStatus.Paused) {
            FilledIconButton(
                onClick = onStop,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(0xFFB3261E),
                    contentColor = Color.White
                ),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = stringResource(HomeR.applications_ashbike_apps_wear_features_home_stop_ride_description)
                )
            }
        }
    }
}

@Composable
private fun StatusLine(uiState: WearBikeUiState) {
    val (text, color) = when (uiState.status) {
        RideStatus.Idle -> return
        RideStatus.AcquiringGps ->
            stringResource(HomeR.applications_ashbike_apps_wear_features_home_acquiring_gps) to Color(0xFFFFB74D)
        RideStatus.Riding -> uiState.duration to Color.LightGray
        RideStatus.Paused -> stringResource(HomeR.applications_ashbike_apps_wear_features_home_paused) to Color(0xFFFFB74D)
    }
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Paused, small")
@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true, name = "Paused, large")
@Composable
fun WearHomePausedPreview() {
    MaterialTheme {
        WearHomeContent(
            uiState = WearBikeUiState(
                speedKmh = 0f, distanceMeters = 12_400f, duration = "42:10", heartRate = 118,
                calories = 310, status = RideStatus.Paused
            ),
            onPrimaryAction = {},
            onStop = {}
        )
    }
}
