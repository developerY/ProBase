package com.zoewave.probase.seacatz.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.OfficialWarningBanner
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzUiState
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ActivityAssessmentState
import com.seacatz.core.domain.model.ActivityOutlookState
import com.seacatz.core.domain.model.ForecastHorizon
import com.seacatz.core.domain.model.ForecastPoint
import com.seacatz.core.domain.model.UnitConverter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun ForecastScreen(
    state: SeaCatzUiState,
    onSelectHorizon: (ForecastHorizon) -> Unit,
    onNavigateSafety: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    val report = state.brainReport
    val snapshot = state.snapshot
    val horizon = state.preferences.forecastHorizon
    val unitSystem = state.preferences.unitSystem
    val tzId = state.activeLocation?.timezoneId ?: "UTC"
    val zone = remember(tzId) { runCatching { ZoneId.of(tzId) }.getOrDefault(ZoneId.of("UTC")) }
    val tzShort = remember(tzId, state.nowEpochMs) {
        Instant.ofEpochMilli(state.nowEpochMs).atZone(zone).format(DateTimeFormatter.ofPattern("zzz"))
    }
    val hourFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dayHourFmt = remember { DateTimeFormatter.ofPattern("EEE HH:mm") }

    val windowEndMs = state.nowEpochMs + horizon.hours * 3_600_000L
    val windowPoints = remember(snapshot, horizon, state.nowEpochMs) {
        val raw = snapshot?.hourlyForecast
            ?.filter { it.validAtEpochMs in (state.nowEpochMs - 3_600_000L)..windowEndMs }
            ?.sortedBy { it.validAtEpochMs }
            .orEmpty()
        when (horizon) {
            ForecastHorizon.HOURS_24 -> raw.take(8)
            ForecastHorizon.DAYS_3 -> raw.filterIndexed { i, _ -> i % 2 == 0 }.take(12)
            ForecastHorizon.DAYS_7 -> raw.filterIndexed { i, _ -> i % 4 == 0 }.take(14)
        }
    }

    val chartPoints = remember(windowPoints) { windowPoints.take(8) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        report?.activeWarnings?.firstOrNull()?.let { warning ->
            item(key = "forecast-warning-banner") {
                OfficialWarningBanner(
                    warning = warning,
                    timezoneId = tzId,
                    ctaLabel = "Safety",
                    onActionClick = onNavigateSafety,
                )
            }
        }

        // Horizon Selector (24h / 3d / 7d) + Confidence note
        item(key = "horizon-selector") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Forecast horizon", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text("Local time ($tzShort)", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ForecastHorizon.entries.forEach { item ->
                        val selected = item == horizon
                        Surface(
                            onClick = { onSelectHorizon(item) },
                            shape = CircleShape,
                            color = if (selected) cs.primary else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                )
                            }
                        }
                    }
                }

                if (report != null) {
                    Text(
                        text = report.forecastResult.confidenceNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        // Forecast Intelligence Trend & Sport Outlook Card (Sand surface)
        if (report != null) {
            item(key = "trend-and-outlook") {
                val outlookColors = when (report.outlookState) {
                    ActivityOutlookState.IMPROVING -> extended.favorableContainer to extended.onFavorableContainer
                    ActivityOutlookState.DETERIORATING,
                    ActivityOutlookState.VARIABLE -> extended.mixedContainer to extended.onMixedContainer
                    else -> cs.surfaceVariant to cs.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.sand,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Timeline, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = report.forecastResult.generalTrend.label.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extended.onSand,
                                )
                            }
                            ProvenancePill(
                                label = report.outlookState.label,
                                backgroundColor = outlookColors.first,
                                contentColor = outlookColors.second,
                            )
                        }

                        Text(
                            text = report.outlookSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.onSand,
                        )
                    }
                }
            }
        }

        // Wind & Tide Dual Chart with Mandatory Textual Summary (Spec Section 15.8)
        item(key = "wind-tide-chart") {
            val peakWindPt = chartPoints.maxByOrNull { it.windSpeedMs ?: -1.0 }
            val peakTidePt = chartPoints.maxByOrNull { it.tideHeightMeters ?: -1.0 }
            val chartTextSummary = buildString {
                append("Solid line: Wind speed")
                peakWindPt?.windSpeedMs?.let { w ->
                    val t = Instant.ofEpochMilli(peakWindPt.validAtEpochMs).atZone(zone).format(hourFmt)
                    append(" (peak ${UnitConverter.formatSpeedValue(w, unitSystem)} ${unitSystem.windUnitLabel} at $t)")
                }
                append(". Dashed line: Tide height")
                peakTidePt?.tideHeightMeters?.let { h ->
                    val t = Instant.ofEpochMilli(peakTidePt.validAtEpochMs).atZone(zone).format(hourFmt)
                    append(" (High ${UnitConverter.formatHeightValue(h, unitSystem)} ${unitSystem.waveUnitLabel} at $t)")
                }
                append(".")
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Wind (${unitSystem.windUnitLabel}) & Tide (${unitSystem.waveUnitLabel} LAT)",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        ProvenancePill(
                            label = "FCST",
                            backgroundColor = extended.seaGlass,
                            contentColor = extended.onSeaGlass,
                        )
                    }

                    if (chartPoints.size >= 2) {
                        WindTideCanvasChart(
                            points = chartPoints,
                            contentDesc = chartTextSummary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val axisLabels = listOf(
                                chartPoints.first(),
                                chartPoints[chartPoints.size / 3],
                                chartPoints[(chartPoints.size * 2) / 3],
                                chartPoints.last(),
                            )
                            axisLabels.forEach { pt ->
                                val label = Instant.ofEpochMilli(pt.validAtEpochMs)
                                    .atZone(zone)
                                    .format(if (horizon == ForecastHorizon.HOURS_24) hourFmt else dayHourFmt)
                                Text(text = label, style = MonoSmallStyle, color = cs.onSurfaceVariant)
                            }
                        }
                    } else {
                        Text(
                            text = "Insufficient forecast series to plot chart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
                    Text(
                        text = chartTextSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        // Combined Timeline Section Header
        item(key = "timeline-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Timeline", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text("All values FCST", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }

        // Combined Timeline 4-Column Rows
        items(windowPoints, key = { it.validAtEpochMs }) { point ->
            val alpha = if (snapshot?.isSampleData == true) 0.5f else 1.0f
            val stepState = report?.stepAssessments?.get(point.validAtEpochMs)
            val timeLabel = Instant.ofEpochMilli(point.validAtEpochMs)
                .atZone(zone)
                .format(if (horizon == ForecastHorizon.HOURS_24) hourFmt else dayHourFmt)

            val (stateText, stateColor) = when (stepState) {
                ActivityAssessmentState.FAVORABLE -> "Favorable" to extended.favorable
                ActivityAssessmentState.MIXED -> "Mixed" to extended.mixed
                ActivityAssessmentState.UNFAVORABLE -> "Unfavorable" to cs.error
                ActivityAssessmentState.RULES_NOT_CONFIGURED -> "No rules" to cs.onSurfaceVariant
                else -> "FCST" to cs.onSurfaceVariant
            }

            val windMain = point.windSpeedMs?.let { spd ->
                val dir = point.windDirectionFromDeg?.let { " ${UnitConverter.degreesToCompass(it)}" } ?: ""
                "${UnitConverter.formatSpeedValue(spd, unitSystem)} ${unitSystem.windUnitLabel}$dir"
            } ?: "—"
            val windGust = point.windGustMs?.let {
                "G ${UnitConverter.formatSpeedValue(it, unitSystem)} ${unitSystem.windUnitLabel}"
            } ?: "—"

            val waveMain = point.waveHeightMeters?.let {
                "${UnitConverter.formatHeightValue(it, unitSystem)} ${unitSystem.waveUnitLabel}"
            } ?: "—"
            val waveSub = if (point.wavePeriodSeconds != null && point.waveDirectionFromDeg != null) {
                "${point.wavePeriodSeconds!!.roundToInt()} s ${UnitConverter.degreesToCompass(point.waveDirectionFromDeg!!)}"
            } else {
                "—"
            }

            val tideMain = point.tideHeightMeters?.let {
                "${UnitConverter.formatHeightValue(it, unitSystem)} ${unitSystem.waveUnitLabel}"
            } ?: "—"

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerLowest.copy(alpha = alpha),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = alpha)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .alpha(alpha),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(timeLabel, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(stateText, style = MaterialTheme.typography.labelMedium, color = stateColor)
                    }
                    Column(modifier = Modifier.weight(1.1f)) {
                        Text(windMain, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text(windGust, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(waveMain, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text(waveSub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Column(
                        modifier = Modifier.weight(0.9f),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(tideMain, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, textAlign = TextAlign.End)
                        Text(point.tidePhase.label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, textAlign = TextAlign.End)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun WindTideCanvasChart(
    points: List<ForecastPoint>,
    contentDesc: String,
) {
    val cs = MaterialTheme.colorScheme
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .semantics { contentDescription = contentDesc },
    ) {
        val w = size.width
        val h = size.height
        val padX = 12f
        val padTop = 14f
        val padBottom = 14f
        val usableW = w - padX * 2
        val usableH = h - padTop - padBottom

        // Horizontal baseline grid lines
        listOf(0.22f, 0.50f, 0.78f).forEach { frac ->
            val y = h * frac
            drawLine(
                color = cs.surfaceVariant,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 2f,
            )
        }

        val windVals = points.map { it.windSpeedMs ?: 0.0 }
        val maxWind = (windVals.maxOrNull() ?: 12.0).coerceAtLeast(10.0)
        val minWind = 0.0

        val tideVals = points.map { it.tideHeightMeters ?: 1.0 }
        val maxTide = (tideVals.maxOrNull() ?: 2.5).coerceAtLeast(2.0)
        val minTide = (tideVals.minOrNull() ?: 0.0).coerceAtMost(0.2)

        fun xAt(index: Int): Float = padX + (index.toFloat() / (points.size - 1).coerceAtLeast(1)) * usableW
        fun yWind(v: Double): Float {
            val norm = ((v - minWind) / (maxWind - minWind).coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
            return padTop + (1f - norm) * usableH
        }
        fun yTide(v: Double): Float {
            val norm = ((v - minTide) / (maxTide - minTide).coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f)
            return padTop + (1f - norm) * usableH
        }

        // Tide curve (Lagoon, dashed)
        val tidePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                val x = xAt(idx)
                val y = yTide(pt.tideHeightMeters ?: 1.0)
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = tidePath,
            color = cs.secondary,
            style = Stroke(
                width = 5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            ),
        )

        // Wind curve (Deep Ocean, solid)
        val windPath = Path().apply {
            points.forEachIndexed { idx, pt ->
                val x = xAt(idx)
                val y = yWind(pt.windSpeedMs ?: 0.0)
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = windPath,
            color = cs.primary,
            style = Stroke(width = 6f, cap = StrokeCap.Round),
        )

        // Wind data point circles
        points.forEachIndexed { idx, pt ->
            drawCircle(
                color = cs.primary,
                radius = 7f,
                center = Offset(xAt(idx), yWind(pt.windSpeedMs ?: 0.0)),
            )
        }
    }
}
