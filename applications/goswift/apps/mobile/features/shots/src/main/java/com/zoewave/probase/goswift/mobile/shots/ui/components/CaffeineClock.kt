package com.zoewave.probase.goswift.mobile.shots.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.model.CaffeineShot
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun CaffeineClock(
    shots: List<CaffeineShot>,
    halfLifeHours: Double = 5.0,
    modifier: Modifier = Modifier
) {
    val safeHalfLife = halfLifeHours.coerceAtLeast(1.0)
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val arcBaseColor = Color(0xFFFF6F61)
    val handColor = MaterialTheme.colorScheme.secondary

    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val strokeWidth = 8.dp.toPx()
            val clockRadius = radius - strokeWidth

            drawCircle(
                color = ringColor,
                radius = clockRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            for (i in 0 until 12) {
                val angle = (i * 30).toDouble() * Math.PI / 180.0
                val start = Offset(
                    (center.x + (clockRadius - 10.dp.toPx()) * sin(angle)).toFloat(),
                    (center.y - (clockRadius - 10.dp.toPx()) * cos(angle)).toFloat()
                )
                val end = Offset(
                    (center.x + clockRadius * sin(angle)).toFloat(),
                    (center.y - clockRadius * cos(angle)).toFloat()
                )
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx()
                )
            }

            shots.filter { !it.isPlanned }.take(8).forEach { shot ->
                val shotTime = Instant.ofEpochMilli(shot.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()

                val startAngle = ((shotTime.hour % 12) * 30f + shotTime.minute * 0.5f) - 90f

                for (h in 0 until 12) {
                    val concentration = 0.5.pow(h.toDouble() / safeHalfLife)
                    if (concentration > 0.05) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    arcBaseColor.copy(alpha = (concentration * 0.65).toFloat()),
                                    arcBaseColor.copy(alpha = (concentration * 0.30).toFloat())
                                )
                            ),
                            startAngle = startAngle + (h * 30f),
                            sweepAngle = 30f,
                            useCenter = false,
                            topLeft = Offset(center.x - clockRadius, center.y - clockRadius),
                            size = Size(clockRadius * 2f, clockRadius * 2f),
                            style = Stroke(width = strokeWidth * 1.4f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            val nowLocal = LocalTime.now(ZoneId.systemDefault())
            val currentAngle = ((nowLocal.hour % 12) * 30f + nowLocal.minute * 0.5f) * Math.PI.toFloat() / 180f

            drawLine(
                color = handColor,
                start = center,
                end = Offset(
                    center.x + (clockRadius * 0.78f) * sin(currentAngle),
                    center.y - (clockRadius * 0.78f) * cos(currentAngle)
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
