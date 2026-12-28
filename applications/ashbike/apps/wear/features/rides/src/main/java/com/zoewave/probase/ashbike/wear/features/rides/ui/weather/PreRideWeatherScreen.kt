package com.zoewave.probase.ashbike.wear.features.rides.ui.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.zoewave.ashbike.wear.rides.R.string as RidesR

// ==========================================
// 1. UI State Model
// ==========================================
data class WeatherState(
    val condition: String,       // e.g., "Sunny", "Cloudy", "Rain"
    val temperature: Int,
    val windSpeed: Float,
    val humidity: Int?,
    val isMetric: Boolean = true // To toggle between C/kmh and F/mph
)

// ==========================================
// 2. The Main Screen
// ==========================================
@Composable
fun WeatherRoute(
    onRideStarted: () -> Unit,
    viewModel: WeatherViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    PreRideWeatherScreen(
        state = state,
        onRetryClick = viewModel::load,
        onStartRideClick = {
            viewModel.startRide()
            onRideStarted()
        }
    )
}

@Composable
fun PreRideWeatherScreen(
    state: WeatherUiState,
    onRetryClick: () -> Unit,
    onStartRideClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScalingLazyColumn(
        modifier = modifier.fillMaxSize().background(Color.Black),
        contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val weather = (state as? WeatherUiState.Ready)?.weather
        if (weather == null) {
            item {
                Text(
                    text = stringResource(
                        when (state) {
                            WeatherUiState.NoLocation -> RidesR.applications_ashbike_apps_wear_features_rides_weather_no_location
                            WeatherUiState.Unavailable -> RidesR.applications_ashbike_apps_wear_features_rides_weather_unavailable
                            else -> RidesR.applications_ashbike_apps_wear_features_rides_fetching_weather
                        }
                    ),
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )
            }
            if (state != WeatherUiState.Loading) {
                item {
                    Button(onClick = onRetryClick, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_try_again))
                    }
                }
            }
            item { WeatherSource() }
            return@ScalingLazyColumn
        }

        // --- 1. Main Condition Icon ---
        item {
            val (icon, tint) = getWeatherIconAndColor(weather.condition)
            Icon(
                imageVector = icon,
                contentDescription = null, // Set to null if the text below describes it
                tint = tint,
                modifier = Modifier.size(48.dp).padding(bottom = 8.dp)
            )
        }

        // --- 2. Huge Temperature Display ---
        item {
            val tempUnit = if (weather.isMetric) "°C" else "°F"
            Text(
                text = "${weather.temperature}$tempUnit",
                style = MaterialTheme.typography.display2, // Largest font available
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        item {
            Text(
                text = weather.condition,
                style = MaterialTheme.typography.title3,
                color = Color.LightGray,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // --- 3. Cycling Specifics (Wind & Humidity) ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Wind Widget
                val speedUnit = if (weather.isMetric) stringResource(RidesR.applications_ashbike_apps_wear_features_rides_speed_unit_kmh) else stringResource(RidesR.applications_ashbike_apps_wear_features_rides_speed_unit_mph)
                WeatherSubMetric(
                    icon = Icons.Default.Air,
                    value = "${weather.windSpeed.toInt()} $speedUnit",
                    label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_wind_label),
                    iconTint = Color(0xFF90CAF9) // Light Blue
                )

                // Humidity Widget
                if (weather.humidity != null) WeatherSubMetric(
                    icon = Icons.Default.WaterDrop,
                    value = "${weather.humidity}%",
                    label = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_humid_label),
                    iconTint = Color(0xFF81D4FA) // Cyan
                )
            }
        }

        // --- 4. The Action Button ---
        item {
            Button(
                onClick = onStartRideClick,
                colors = ButtonDefaults.primaryButtonColors(backgroundColor = Color(0xFF4CAF50)), // Green for GO
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.DirectionsBike, contentDescription = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_start_icon_description))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_start_ride), fontWeight = FontWeight.Bold)
                }
            }
        }
        item { WeatherSource() }
    }
}

@Composable
private fun WeatherSource() {
    Text(
        text = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_weather_source),
        style = MaterialTheme.typography.caption3,
        color = Color.Gray,
        textAlign = TextAlign.Center
    )
}

// Helper Composable for the small bottom metrics
@Composable
private fun WeatherSubMetric(icon: ImageVector, value: String, label: String, iconTint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.body2, color = Color.White)
        Text(text = label, style = MaterialTheme.typography.caption3, color = Color.Gray)
    }
}

// Helper to map a string condition to a Material Icon
private fun getWeatherIconAndColor(condition: String): Pair<ImageVector, Color> {
    return when (condition.lowercase()) {
        "sunny", "clear" -> Pair(Icons.Default.WbSunny, Color(0xFFFFEB3B)) // Yellow
        "rain", "showers", "drizzle", "thunderstorm" -> Pair(Icons.Default.WaterDrop, Color(0xFF2196F3)) // Blue
        else -> Pair(Icons.Default.Cloud, Color(0xFFB0BEC5)) // Gray Cloud
    }
}

// ==========================================
// 3. Previews
// ==========================================
@Preview(
    device = WearDevices.SMALL_ROUND,
    showSystemUi = true,
    backgroundColor = 0xFF000000,
    showBackground = true,
    name = "Weather - Clear"
)
@Composable
fun PreRideWeatherScreenPreviewSunny() {
    MaterialTheme {
        PreRideWeatherScreen(
            state = WeatherUiState.Ready(WeatherState("Sunny", 22, 14f, 45, true)),
            onRetryClick = {},
            onStartRideClick = {}
        )
    }
}