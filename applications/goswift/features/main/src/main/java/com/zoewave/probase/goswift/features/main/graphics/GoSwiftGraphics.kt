package com.zoewave.probase.goswift.features.main.graphics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.data.stats.DayTotal
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One fixed colour per thing measured, in every chart. Each theme's set was checked for contrast
 * and colour-blind separation, so do not change one colour without checking all three again.
 */
object GraphicsColors {
    val caffeine: Color
        @Composable @ReadOnlyComposable get() = pick(Color(0xFFD9483B), Color(0xFFF0655A))
    val water: Color
        @Composable @ReadOnlyComposable get() = pick(Color(0xFF2A78D6), Color(0xFF3987E5))
    val food: Color
        @Composable @ReadOnlyComposable get() = pick(Color(0xFF1B8F6A), Color(0xFF22A57C))

    @Composable
    @ReadOnlyComposable
    private fun pick(light: Color, dark: Color) =
        if (MaterialTheme.colorScheme.background.luminance() < 0.5f) dark else light
}

/** Dash pattern for limits, goals and thresholds. */
fun DrawScope.referenceDash(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))

@Composable
fun GraphicCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** Chart title on the left, the value being read on the right, or below when text is large. */
@Composable
fun GraphicHeader(title: String, value: String) {
    SplitRow {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun GraphicCaption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Explains the dashed line in a chart. */
@Composable
fun ReferenceKey(text: String) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(width = 20.dp, height = 8.dp)) {
            drawLine(
                color, Offset(0f, center.y), Offset(size.width, center.y), 1.5.dp.toPx(), pathEffect = referenceDash()
            )
        }
        GraphicCaption(text)
    }
}

/** Progress towards [max]. [pending] is drawn paler after [value], e.g. a drink not logged yet. */
@Composable
fun MeterBar(
    value: Double,
    max: Double,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    pending: Double = 0.0
) {
    Canvas(
        modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics { contentDescription = description }
    ) {
        val safeMax = max.coerceAtLeast(1.0)
        val filled = (value / safeMax).coerceIn(0.0, 1.0).toFloat() * size.width
        val withPending = ((value + pending) / safeMax).coerceIn(0.0, 1.0).toFloat() * size.width
        val outline = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.height / 2))) }
        clipPath(outline) {
            drawRect(color.copy(alpha = 0.18f))
            drawRect(color.copy(alpha = 0.5f), size = Size(withPending, size.height))
            drawRect(color, size = Size(filled, size.height))
        }
    }
}

/** [name] is read out in full; [axisLabel] is drawn under the bar when not blank. */
data class ChartBar(val name: String, val axisLabel: String, val value: Double)

fun weekBars(days: List<DayTotal>): List<ChartBar> = days.mapIndexed { index, day ->
    val weekday = day.date.dayOfWeek
    ChartBar(
        name = if (index == days.lastIndex) "Today" else weekday.getDisplayName(TextStyle.FULL, Locale.getDefault()),
        axisLabel = if (index == days.lastIndex) "Today" else weekday.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
        value = day.total
    )
}

fun hourBars(hours: List<Double>): List<ChartBar> = hours.mapIndexed { hour, total ->
    val name = "${if (hour % 12 == 0) 12 else hour % 12} ${if (hour < 12) "AM" else "PM"}"
    ChartBar(name = name, axisLabel = if (hour % 6 == 0) name else "", value = total)
}

/** Bars from one baseline. Tap a bar to read it; screen readers get every value that is not zero. */
@Composable
fun BarChartCard(
    title: String,
    bars: List<ChartBar>,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier,
    initialSelection: Int? = null,
    reference: Double? = null,
    referenceName: String = ""
) {
    var selected by remember(bars.size) { mutableStateOf(initialSelection) }
    val shown = selected?.let(bars::getOrNull)
    // Gives the chart a scale before anything is tapped
    val peakText = bars.maxByOrNull { it.value }?.takeIf { it.value > 0.0 }
        ?.let { "Most: ${it.value.roundToInt()} $unit at ${it.name}" } ?: "Nothing yet"
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val referenceColor = MaterialTheme.colorScheme.onSurfaceVariant
    val referenceText = reference?.let { "$referenceName ${it.roundToInt()} $unit" }
    val description = buildString {
        append(title).append(". ")
        val logged = bars.filter { it.value > 0.0 }
        append(
            if (logged.isEmpty()) "Nothing logged" else logged.joinToString { "${it.name} ${it.value.roundToInt()} $unit" }
        )
        referenceText?.let { append(". ").append(it) }
    }

    GraphicCard(modifier) {
        GraphicHeader(title, shown?.let { "${it.name}: ${it.value.roundToInt()} $unit" } ?: peakText)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(if (isLargeText()) 160.dp else 120.dp)
                .clearAndSetSemantics { contentDescription = description }
                .pointerInput(bars.size) {
                    detectTapGestures { tap ->
                        val index = (tap.x / (size.width / bars.size.toFloat())).toInt().coerceIn(0, bars.lastIndex)
                        selected = if (selected == index) initialSelection else index
                    }
                }
        ) {
            if (bars.isEmpty()) return@Canvas
            val labels = bars.map { textMeasurer.measure(it.axisLabel, labelStyle, maxLines = 1) }
            val baseline = size.height - labels.maxOf { it.size.height } - 4.dp.toPx()
            val top = maxOf(bars.maxOf { it.value }, reference ?: 0.0, 1.0) * 1.08
            val slot = size.width / bars.size
            val barWidth = minOf(24.dp.toPx(), slot - 2.dp.toPx())

            drawLine(axisColor, Offset(0f, baseline), Offset(size.width, baseline), 1.dp.toPx())
            bars.forEachIndexed { index, bar ->
                val center = slot * (index + 0.5f)
                if (bar.value > 0.0) {
                    // At least 2 dp, so a small log is still visible
                    val barHeight = (bar.value / top * baseline).toFloat().coerceAtLeast(2.dp.toPx())
                    val radius = CornerRadius(minOf(4.dp.toPx(), barHeight, barWidth / 2))
                    val shape = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(center - barWidth / 2, baseline - barHeight, center + barWidth / 2, baseline),
                                topLeft = radius,
                                topRight = radius
                            )
                        )
                    }
                    drawPath(shape, if (selected == null || selected == index) color else color.copy(alpha = 0.5f))
                }
            }
            // Right to left, skipping any label that would touch the one after it
            var nextLabelStart = Float.POSITIVE_INFINITY
            for (index in bars.indices.reversed()) {
                val label = labels[index]
                if (bars[index].axisLabel.isEmpty()) continue
                val x = (slot * (index + 0.5f) - label.size.width / 2)
                    .coerceIn(0f, maxOf(0f, size.width - label.size.width))
                if (x + label.size.width + 4.dp.toPx() > nextLabelStart) continue
                drawText(label, topLeft = Offset(x, baseline + 4.dp.toPx()))
                nextLabelStart = x
            }
            reference?.let {
                val y = baseline - (it / top * baseline).toFloat()
                drawLine(
                    referenceColor, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = referenceDash()
                )
            }
        }
        referenceText?.let { ReferenceKey(it) }
    }
}

/** A glass that fills up towards the goal, which is marked by the dashed line near the rim. */
@Composable
fun WaterGlass(progress: Float, description: String, modifier: Modifier = Modifier) {
    val water = GraphicsColors.water
    val glass = MaterialTheme.colorScheme.outline
    val goal = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.clipToBounds().clearAndSetSemantics { contentDescription = description }) {
        val inset = 2.dp.toPx()
        val taper = size.width * 0.14f
        val shape = Path().apply {
            moveTo(inset, inset)
            lineTo(taper, size.height - inset)
            lineTo(size.width - taper, size.height - inset)
            lineTo(size.width - inset, inset)
        }
        val goalY = size.height * 0.14f
        val level = size.height - inset - (size.height - inset - goalY) * progress.coerceIn(0f, 1f)
        clipPath(Path().apply { addPath(shape); close() }) {
            drawRect(water.copy(alpha = 0.12f))
            drawRect(water, topLeft = Offset(0f, level), size = Size(size.width, size.height - level))
            drawLine(goal, Offset(0f, goalY), Offset(size.width, goalY), 1.5.dp.toPx(), pathEffect = referenceDash())
        }
        drawPath(shape, glass, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A small cup filled in proportion to a drink's caffeine. Decorative: the amount is always written beside it. */
@Composable
fun DrinkCup(fill: Float, modifier: Modifier = Modifier) {
    val color = GraphicsColors.caffeine
    Canvas(modifier.size(20.dp)) {
        val right = size.width * 0.74f
        val body = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(1.dp.toPx(), 2.dp.toPx(), right, size.height - 2.dp.toPx()),
                    bottomLeft = CornerRadius(5.dp.toPx()),
                    bottomRight = CornerRadius(5.dp.toPx())
                )
            )
        }
        clipPath(body) {
            val level = size.height * (1f - fill.coerceIn(0.1f, 1f))
            drawRect(color, topLeft = Offset(0f, level), size = Size(size.width, size.height - level))
        }
        drawPath(body, color, style = Stroke(1.5.dp.toPx()))
        drawArc(
            color, -90f, 180f, false,
            topLeft = Offset(right - 4.dp.toPx(), size.height * 0.28f),
            size = Size(8.dp.toPx(), size.height * 0.4f),
            style = Stroke(1.5.dp.toPx())
        )
    }
}
