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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.features.main.graphics.GraphicsColors
import com.zoewave.probase.goswift.model.CaffeineShot
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val TWELVE_HOURS_MILLIS = 12 * 3_600_000L

@Composable
fun CaffeineClock(
    shots: List<CaffeineShot>,
    halfLifeHours: Double = 5.0,
    modifier: Modifier = Modifier
) {
    val safeHalfLife = halfLifeHours.coerceAtLeast(1.0)
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val arcBaseColor = GraphicsColors.caffeine
    val surfaceColor = MaterialTheme.colorScheme.background
    val handColor = MaterialTheme.colorScheme.secondary
    val textMeasurer = rememberTextMeasurer()
    val numeralStyle = MaterialTheme.typography.labelMedium.copy(color = tickColor)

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

            listOf("12", "3", "6", "9").forEachIndexed { i, hour ->
                val angle = i * Math.PI / 2
                val numeral = textMeasurer.measure(hour, numeralStyle)
                val distance = clockRadius - 24.dp.toPx()
                drawText(
                    numeral,
                    topLeft = Offset(
                        (center.x + distance * sin(angle)).toFloat() - numeral.size.width / 2f,
                        (center.y - distance * cos(angle)).toFloat() - numeral.size.height / 2f
                    )
                )
            }

            // Only drinks from the last 12 hours: older ones would point at the wrong hour
            val nowMillis = System.currentTimeMillis()
            val recent = shots.filter { !it.isPlanned && nowMillis - it.timestamp in 0 until TWELVE_HOURS_MILLIS }
            fun angleOf(shot: CaffeineShot): Float {
                val time = Instant.ofEpochMilli(shot.timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
                return (time.hour % 12) * 30f + time.minute * 0.5f - 90f
            }
            recent.forEach { shot ->
                // One segment per 10 minutes (5 degrees), from the drink until now
                val hoursAgo = (nowMillis - shot.timestamp) / 3_600_000.0
                val sweep = (hoursAgo * 30).toFloat()
                var drawn = 0f
                while (drawn < sweep) {
                    val segment = minOf(5f, sweep - drawn)
                    drawArc(
                        color = arcBaseColor.copy(alpha = 0.8f * 0.5.pow(drawn / 30.0 / safeHalfLife).toFloat()),
                        startAngle = angleOf(shot) + drawn,
                        sweepAngle = segment,
                        useCenter = false,
                        topLeft = Offset(center.x - clockRadius, center.y - clockRadius),
                        size = Size(clockRadius * 2f, clockRadius * 2f),
                        style = Stroke(width = strokeWidth)
                    )
                    drawn += segment
                }
            }
            recent.forEach { shot ->
                val angle = angleOf(shot) * Math.PI / 180.0
                val dot = Offset(
                    (center.x + clockRadius * cos(angle)).toFloat(),
                    (center.y + clockRadius * sin(angle)).toFloat()
                )
                drawCircle(surfaceColor, 8.dp.toPx(), dot)
                drawCircle(arcBaseColor, 6.dp.toPx(), dot)
            }

            val nowLocal = LocalTime.now(ZoneId.systemDefault())
            val currentAngle = ((nowLocal.hour % 12) * 30f + nowLocal.minute * 0.5f) * Math.PI.toFloat() / 180f

            drawLine(
                color = handColor,
                start = center,
                end = Offset(
                    center.x + (clockRadius * 0.6f) * sin(currentAngle),
                    center.y - (clockRadius * 0.6f) * cos(currentAngle)
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
