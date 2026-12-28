package com.zoewave.probase.ashbike.wear.features.rides.ui.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.ashbike.wear.rides.R.string as RidesR

private val MAP_PADDING = 58.dp

@Composable
fun WearRideMapScreen(
    plot: RoutePlot,
    units: UnitSystem,
    modifier: Modifier = Modifier
) {
    // Theme Colors based on your image
    val mapBackground = Color(0xFFC5E1A5) // Light Green
    val gridColor = Color.White.copy(alpha = 0.3f)
    val slowColor = Color(0xFFD32F2F) // Red
    val fastColor = Color(0xFFFFD54F) // Yellow

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(mapBackground)
    ) {
        val density = LocalDensity.current
        // Room for the round edge and the legend, so the route never touches either.
        val pixelsPerMeter = with(density) {
            plot.scaleToFit((maxWidth - MAP_PADDING * 2).toPx(), (maxHeight - MAP_PADDING * 2).toPx())
        }
        // ==========================================
        // 1. The Canvas (Grid and Route)
        // ==========================================
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw Grid Lines
            val gridSize = 40.dp.toPx()
            var xPos = 0f
            while (xPos < size.width) {
                drawLine(gridColor, Offset(xPos, 0f), Offset(xPos, size.height), 1f)
                xPos += gridSize
            }
            var yPos = 0f
            while (yPos < size.height) {
                drawLine(gridColor, Offset(0f, yPos), Offset(size.width, yPos), 1f)
                yPos += gridSize
            }

            val left = (size.width - plot.widthMeters.toFloat() * pixelsPerMeter) / 2
            val top = (size.height - plot.heightMeters.toFloat() * pixelsPerMeter) / 2
            fun RoutePlot.Point.onScreen() =
                Offset(left + x.toFloat() * pixelsPerMeter, top + y.toFloat() * pixelsPerMeter)

            // Draw line segments color-coded by speed
            plot.relativeSpeeds.forEachIndexed { i, speed ->
                drawLine(
                    color = lerp(slowColor, fastColor, speed),
                    start = plot.points[i].onScreen(),
                    end = plot.points[i + 1].onScreen(),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Draw Start Marker (Red Square)
            val startCoords = plot.points.first().onScreen()
            drawRect(
                color = slowColor,
                topLeft = Offset(startCoords.x - 6f, startCoords.y - 6f),
                size = androidx.compose.ui.geometry.Size(12f, 12f)
            )

            // Draw End Marker (Yellow Dot)
            val endCoords = plot.points.last().onScreen()
            drawCircle(
                color = fastColor,
                radius = 8f,
                center = endCoords
            )
        }

        // ==========================================
        // 2. Overlays (UI Elements)
        // ==========================================

        // North Arrow (Top Right)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 60.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_north_label), style = MaterialTheme.typography.caption3, color = Color.Black)
            Icon(
                imageVector = Icons.Default.ArrowUpward,
                contentDescription = stringResource(RidesR.applications_ashbike_apps_wear_features_rides_north_icon_description),
                tint = Color.Black,
                modifier = Modifier.size(16.dp)
            )
        }

        // Scale Line (above the legend)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // A round distance that takes up about a fifth of the screen.
            val barMeters = 40.dp.value * density.density / pixelsPerMeter
            val inLargeUnit = units.distance(barMeters) >= 1f
            val shown = roundScale(if (inLargeUnit) units.distance(barMeters) else units.elevation(barMeters))
            val shownMeters = shown / (if (inLargeUnit) units.distance(1f) else units.elevation(1f))
            Box(
                modifier = Modifier
                    .width(with(density) { (shownMeters * pixelsPerMeter).toDp() })
                    .height(2.dp)
                    .background(Color.Black)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(
                    RidesR.applications_ashbike_apps_wear_features_rides_whole_value_with_unit,
                    shown,
                    if (inLargeUnit) units.distanceLabel else units.elevationLabel
                ),
                style = MaterialTheme.typography.caption3,
                color = Color.Black
            )
        }

        // Speed Legend (Bottom Center)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_speed_slow), style = MaterialTheme.typography.caption3, color = Color.Black)
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(listOf(slowColor, fastColor))
                    )
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(RidesR.applications_ashbike_apps_wear_features_rides_speed_fast), style = MaterialTheme.typography.caption3, color = Color.Black)
        }
    }
}

// ==========================================
// Previews
// ==========================================
@Preview(
    device = WearDevices.SMALL_ROUND,
    showSystemUi = true,
    name = "Wear Polyline Map"
)
@Composable
fun WearRideMapScreenPreview() {
    // Mock coordinates that form a zig-zag route similar to your image
    val baseTime = System.currentTimeMillis()
    val mockRoute = listOf(
        LocationPoint(40.7600, -73.9800, null, baseTime),
        LocationPoint(40.7620, -73.9780, null, baseTime + 1000),
        LocationPoint(40.7610, -73.9740, null, baseTime + 2000),
        LocationPoint(40.7630, -73.9720, null, baseTime + 3000),
        LocationPoint(40.7620, -73.9680, null, baseTime + 4000),
        LocationPoint(40.7640, -73.9660, null, baseTime + 5000)
    )

    MaterialTheme {
        // A Box to clip the map to a circle just in case it runs on a square emulator
        Box(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
            WearRideMapScreen(plot = RoutePlot.from(mockRoute)!!, units = UnitSystem.METRIC)
        }
    }
}