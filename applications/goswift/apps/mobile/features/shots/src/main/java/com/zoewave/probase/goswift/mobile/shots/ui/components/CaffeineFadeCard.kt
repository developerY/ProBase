package com.zoewave.probase.goswift.mobile.shots.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.data.caffeine.TelemetryPoint
import com.zoewave.probase.goswift.features.main.graphics.GraphicCaption
import com.zoewave.probase.goswift.features.main.graphics.GraphicCard
import com.zoewave.probase.goswift.features.main.graphics.GraphicHeader
import com.zoewave.probase.goswift.features.main.graphics.GraphicsColors
import com.zoewave.probase.goswift.features.main.graphics.ReferenceKey
import com.zoewave.probase.goswift.features.main.graphics.referenceDash
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import com.zoewave.probase.goswift.features.main.graphics.isLargeText

/** Estimated caffeine over time against the sleep threshold. Tap or drag across it to read any moment. */
@Composable
fun CaffeineFadeCard(
    title: String,
    points: List<TelemetryPoint>,
    now: Instant,
    currentRemainingMg: Double,
    sleepThresholdMg: Double,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    var selected by remember { mutableStateOf<Instant?>(null) }
    val currentPoints by rememberUpdatedState(points)
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault()) }
    val hourFormatter = remember { DateTimeFormatter.ofPattern("h a").withZone(ZoneId.systemDefault()) }
    val shown = selected?.let { time -> points.minBy { abs(Duration.between(it.timestamp, time).toMillis()) } }

    val color = GraphicsColors.caffeine
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = ink)
    val peak = maxOf(points.maxOf { it.estimatedRemainingMg }, currentRemainingMg, sleepThresholdMg)
    val top = ceil(peak * 1.1 / 50.0) * 50.0
    val end = points.last()
    val description = "$title. Now ${currentRemainingMg.roundToInt()} mg, " +
        "${end.estimatedRemainingMg.roundToInt()} mg at ${timeFormatter.format(end.timestamp)}. " +
        "Sleep threshold ${sleepThresholdMg.roundToInt()} mg."

    fun timeAt(x: Float, width: Int): Instant {
        val list = currentPoints
        val index = (x / width.coerceAtLeast(1) * list.lastIndex).roundToInt().coerceIn(0, list.lastIndex)
        return list[index].timestamp
    }

    GraphicCard(modifier) {
        GraphicHeader(
            title = title,
            value = shown?.let { "${timeFormatter.format(it.timestamp)}: ${it.estimatedRemainingMg.roundToInt()} mg" }
                ?: "Now: ${currentRemainingMg.roundToInt()} mg"
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(if (isLargeText()) 210.dp else 150.dp)
                .clearAndSetSemantics { contentDescription = description }
                .pointerInput(Unit) {
                    detectTapGestures { tap -> selected = if (selected == null) timeAt(tap.x, size.width) else null }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selected = null },
                        onDragCancel = { selected = null }
                    ) { change, _ -> selected = timeAt(change.position.x, size.width) }
                }
        ) {
            val start = points.first().timestamp
            val span = Duration.between(start, end.timestamp).toMillis().coerceAtLeast(1L).toFloat()
            val labelHeight = textMeasurer.measure("0", labelStyle).size.height
            val baseline = size.height - labelHeight - 4.dp.toPx()
            fun x(time: Instant) = (Duration.between(start, time).toMillis() / span).coerceIn(0f, 1f) * size.width
            fun y(mg: Double) = baseline - (mg / top).coerceIn(0.0, 1.0).toFloat() * (baseline - labelHeight)

            // Scale: a line and label at the top and half way
            listOf(top, top / 2).forEach { mg ->
                drawLine(axisColor, Offset(0f, y(mg)), Offset(size.width, y(mg)), 1.dp.toPx())
                // Skip a label the sleep threshold line would run through or sit on
                val gap = y(mg) - y(sleepThresholdMg)
                if (gap < -4.dp.toPx() || gap > labelHeight + 4.dp.toPx()) {
                    drawText(
                        textMeasurer.measure("${mg.roundToInt()} mg", labelStyle),
                        topLeft = Offset(4.dp.toPx(), y(mg) - labelHeight)
                    )
                }
            }
            drawLine(axisColor, Offset(0f, baseline), Offset(size.width, baseline), 1.dp.toPx())

            val nowX = x(now)
            val past = points.filter { it.timestamp < now }
            val future = points.filter { it.timestamp > now }
            val line = Path()
            past.forEachIndexed { i, p ->
                if (i == 0) line.moveTo(x(p.timestamp), y(p.estimatedRemainingMg))
                else line.lineTo(x(p.timestamp), y(p.estimatedRemainingMg))
            }
            if (past.isEmpty()) line.moveTo(nowX, y(currentRemainingMg)) else line.lineTo(nowX, y(currentRemainingMg))
            future.forEach { line.lineTo(x(it.timestamp), y(it.estimatedRemainingMg)) }

            val area = Path().apply {
                addPath(line)
                lineTo(size.width, baseline)
                lineTo(if (past.isEmpty()) nowX else 0f, baseline)
                close()
            }
            drawPath(area, color.copy(alpha = 0.12f))
            drawLine(
                ink, Offset(0f, y(sleepThresholdMg)), Offset(size.width, y(sleepThresholdMg)), 1.5.dp.toPx(),
                pathEffect = referenceDash()
            )
            drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val marker = shown?.let { Offset(x(it.timestamp), y(it.estimatedRemainingMg)) }
                ?: Offset(nowX, y(currentRemainingMg))
            drawLine(ink, Offset(marker.x, labelHeight.toFloat()), Offset(marker.x, baseline), 1.dp.toPx())
            drawCircle(surface, 7.dp.toPx(), marker)
            drawCircle(color, 5.dp.toPx(), marker)

            val tickTimes = listOf(start, start.plusMillis((span / 2).toLong()), end.timestamp)
            tickTimes.forEachIndexed { i, time ->
                val isNow = abs(Duration.between(time, now).toMinutes()) < 20
                val label = textMeasurer.measure(if (isNow) "Now" else hourFormatter.format(time), labelStyle)
                val left = when (i) {
                    0 -> 0f
                    1 -> size.width / 2 - label.size.width / 2
                    else -> size.width - label.size.width
                }
                drawText(label, topLeft = Offset(left, baseline + 4.dp.toPx()))
            }
        }
        ReferenceKey("Sleep threshold ${sleepThresholdMg.roundToInt()} mg")
        GraphicCaption("An estimate from your logs. Drag across the chart to see any time.")
    }
}
