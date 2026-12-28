package com.zoewave.probase.ashbike.wear.features.home.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.ui.graphics.lerp // ✅ Needed for the color math!
import androidx.compose.ui.res.stringResource
import com.zoewave.probase.ashbike.wear.features.home.RideStatus
import com.zoewave.ashbike.wear.home.R.string as HomeR

@Composable
fun TappableSpeedBox(
    currentSpeed: Float,
    maxSpeed: Float = 40f, // Need maxSpeed to calculate the fraction
    status: RideStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. The exact colors from your WearSpeedometer gauge
    val gaugeGreen = Color(0xFF81C784)
    val gaugeYellow = Color(0xFFFFF176)
    val gaugeRed = Color(0xFFFF5252)

    // 2. The Color Math (Interpolation)
    val fraction = (currentSpeed / maxSpeed).coerceIn(0f, 1f)

    val dynamicSpeedColor = when {
        // If in the bottom half of the speedometer, blend Green -> Yellow
        fraction <= 0.5f -> lerp(start = gaugeGreen, stop = gaugeYellow, fraction = fraction * 2f)
        // If in the top half, blend Yellow -> Red
        else -> lerp(start = gaugeYellow, stop = gaugeRed, fraction = (fraction - 0.5f) * 2f)
    }

    // 3. UI State Logic
    // Uses the dynamic color when tracking, drops back to pure White when paused
    val speedTextColor = if (status == RideStatus.Riding) dynamicSpeedColor else Color.White
    // Tapping starts, pauses, or resumes; the icon shows which.
    val willPause = status == RideStatus.Riding || status == RideStatus.AcquiringGps
    val iconTintColor = if (willPause) Color.White.copy(alpha = 0.25f) else gaugeGreen.copy(alpha = 0.5f)
    val description = when {
        willPause -> HomeR.applications_ashbike_apps_wear_features_home_pause_ride_description
        status == RideStatus.Paused -> HomeR.applications_ashbike_apps_wear_features_home_resume_ride_description
        else -> HomeR.applications_ashbike_apps_wear_features_home_start_ride_description
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        // Background Icon
        Icon(
            imageVector = if (willPause) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(description),
            tint = iconTintColor,
            modifier = Modifier.size(90.dp)
        )

        // Text Stack
        Box(contentAlignment = Alignment.Center) {
            // Outline
            Text(
                text = currentSpeed.toInt().toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Black,
                color = Color.Black,
                style = TextStyle(
                    drawStyle = Stroke(
                        miter = 10f,
                        width = 14f,
                        join = StrokeJoin.Round
                    )
                )
            )

            // Dynamic Color Fill
            Text(
                text = currentSpeed.toInt().toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Black,
                color = speedTextColor // ✅ Matches the exact point on the gauge!
            )
        }
    }
}

// ==========================================
// Previews
// ==========================================
@Preview(name = "Stopped (White)", backgroundColor = 0xFF000000, showBackground = true)
@Composable
fun TappableSpeedBoxStoppedPreview() {
    MaterialTheme {
        TappableSpeedBox(
            currentSpeed = 24f,
            status = RideStatus.Idle,
            onClick = {}
        )
    }
}

@Preview(name = "Tracking - Med Speed (Yellowish)", backgroundColor = 0xFF000000, showBackground = true)
@Composable
fun TappableSpeedBoxTrackingMedPreview() {
    MaterialTheme {
        TappableSpeedBox(
            currentSpeed = 22f, // Right around the middle, will interpolate to yellow-orange
            status = RideStatus.Riding,
            onClick = {}
        )
    }
}

@Preview(name = "Tracking - High Speed (Red)", backgroundColor = 0xFF000000, showBackground = true)
@Composable
fun TappableSpeedBoxTrackingHighPreview() {
    MaterialTheme {
        TappableSpeedBox(
            currentSpeed = 38f, // Pushing max speed, will be deeply red
            status = RideStatus.Riding,
            onClick = {}
        )
    }
}