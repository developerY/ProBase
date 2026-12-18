package com.zoewave.probase.seacatz.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.ActivityStatusBadge
import com.zoewave.probase.seacatz.mobile.ui.components.OfficialWarningBanner
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.components.SourceDetailBottomSheet
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzUiState
import com.zoewave.probase.seacatz.mobile.ui.theme.DisplayLargeMobileStyle
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.IntelligenceSystemType
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.SystemHealth
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.WaterQualityStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    state: SeaCatzUiState,
    onSelectActivity: (ActivityType) -> Unit,
    onNavigateBrain: () -> Unit,
    onNavigateForecast: () -> Unit,
    onNavigateSafety: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    val snapshot = state.snapshot
    val report = state.brainReport
    val unitSystem = state.preferences.unitSystem
    val tzId = state.activeLocation?.timezoneId ?: "UTC"
    val zone = runCatching { ZoneId.of(tzId) }.getOrDefault(ZoneId.of("UTC"))
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var selectedSystemForSheet by remember { mutableStateOf<SystemAssessment?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Hierarchy Level 1: Official Marine Warning Banner (always visible above Brain)
        report?.activeWarnings?.firstOrNull()?.let { warning ->
            item(key = "warning-banner") {
                OfficialWarningBanner(
                    warning = warning,
                    timezoneId = tzId,
                    ctaLabel = "Inspect",
                    onActionClick = onNavigateSafety,
                )
            }
        }

        // Section: Selected Sport + 7-Sport Chips + SeaCatz Brain Summary Card
        item(key = "sport-selector-and-brain") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Selected sport", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text("7 supported activities", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(ActivityType.entries, key = { it.name }) { sport ->
                        val selected = sport == state.preferences.selectedActivity
                        Surface(
                            onClick = { onSelectActivity(sport) },
                            shape = CircleShape,
                            color = if (selected) cs.primary else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = sport.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                )
                            }
                        }
                    }
                }

                // SeaCatz Brain Summary Card
                if (report != null) {
                    val alpha = if (snapshot?.isSampleData == true) 0.5f else 1.0f
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLowest.copy(alpha = alpha),
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = alpha)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp).alpha(alpha),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "SeaCatz Brain · ${report.activity.displayName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                    )
                                    Text(
                                        text = report.headline,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = cs.onSurface,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                ActivityStatusBadge(state = report.assessmentState)
                            }

                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )

                            HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${report.freshSystemsCount}/${report.totalSystemsCount} systems fresh",
                                    style = MonoSmallStyle,
                                    color = cs.onSurfaceVariant,
                                )
                                Button(
                                    onClick = onNavigateBrain,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary,
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("View Brain", style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section: Six Current-Condition Cards (2-column grid)
        item(key = "current-conditions-grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Current conditions", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Text("Tap card for source", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }

                val wind = snapshot?.wind
                val wave = snapshot?.wave
                val tidal = snapshot?.tidal
                val water = snapshot?.water
                val marine = snapshot?.marine
                val weather = snapshot?.weather

                fun openSystem(type: IntelligenceSystemType) {
                    selectedSystemForSheet = report?.systemAssessments?.firstOrNull { it.system == type }
                }

                // Row 1: Wind & Waves
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val windTag = wind?.provenance?.dataKind?.badgeLabel ?: "N/A"
                    val windTagColors = tagColorsFor(wind?.provenance?.dataKind, isPartial = wind == null)
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Wind",
                        icon = Icons.Filled.Air,
                        tag = windTag,
                        tagBg = windTagColors.first,
                        tagFg = windTagColors.second,
                        primaryValue = wind?.sustainedSpeedMs?.let { UnitConverter.formatSpeedValue(it, unitSystem) } ?: "—",
                        unitLabel = unitSystem.windUnitLabel,
                        subtitle = wind?.directionDegrees?.let {
                            "${UnitConverter.degreesToCompass(it)} (from) · ${wind.measurementHeightMeters.toInt()} m"
                        } ?: "No current reading",
                        footerLeft = wind?.gustSpeedMs?.let {
                            "Gust ${UnitConverter.formatSpeedValue(it, unitSystem)} ${unitSystem.windUnitLabel}"
                        } ?: "Gust N/A",
                        footerRight = wind?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.WIND) },
                        isSampleData = snapshot?.isSampleData == true,
                    )

                    val waveTag = wave?.provenance?.dataKind?.badgeLabel ?: "N/A"
                    val waveTagColors = tagColorsFor(wave?.provenance?.dataKind, isPartial = wave == null)
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Waves",
                        icon = Icons.Filled.Waves,
                        tag = waveTag,
                        tagBg = waveTagColors.first,
                        tagFg = waveTagColors.second,
                        primaryValue = wave?.significantHeightMeters?.let { UnitConverter.formatHeightValue(it, unitSystem) } ?: "—",
                        unitLabel = unitSystem.waveUnitLabel,
                        subtitle = if (wave?.dominantPeriodSeconds != null && wave.meanDirectionDegreesFrom != null) {
                            "${wave.dominantPeriodSeconds!!.roundToInt()} s · ${UnitConverter.degreesToCompass(wave.meanDirectionDegreesFrom!!)} (from)"
                        } else {
                            "Not available"
                        },
                        footerLeft = if (wave?.isOffshoreGridModel == true) "Offshore grid" else "Buoy obs",
                        footerRight = wave?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.WAVE) },
                        isSampleData = snapshot?.isSampleData == true,
                    )
                }

                // Row 2: Tides & Water
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val tideTag = tidal?.provenance?.dataKind?.badgeLabel ?: "N/A"
                    val tideTagColors = tagColorsFor(tidal?.provenance?.dataKind, isPartial = tidal == null)
                    val nextExtremeStr = tidal?.nextHigh?.let {
                        val t = Instant.ofEpochMilli(it.timeEpochMs).atZone(zone).format(timeFmt)
                        "${tidal.phase.label} · High $t"
                    } ?: tidal?.phase?.label ?: "Not available"
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Tides",
                        icon = Icons.Filled.Water,
                        tag = tideTag,
                        tagBg = tideTagColors.first,
                        tagFg = tideTagColors.second,
                        primaryValue = tidal?.waterLevelMeters?.let { UnitConverter.formatHeightValue(it, unitSystem) } ?: "—",
                        unitLabel = "${unitSystem.waveUnitLabel} ${tidal?.verticalDatum ?: ""}".trim(),
                        subtitle = nextExtremeStr,
                        footerLeft = tidal?.stationName ?: "Model cell",
                        footerRight = tidal?.provenance?.distanceKm?.let { UnitConverter.formatDistance(it, unitSystem) }
                            ?: tidal?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.TIDAL) },
                        isSampleData = snapshot?.isSampleData == true,
                    )

                    val waterIsPartial = water == null || water.waterQualityStatus == WaterQualityStatus.NO_READING
                    val waterTag = if (waterIsPartial && water != null) "PARTIAL" else (water?.provenance?.dataKind?.badgeLabel ?: "N/A")
                    val waterTagColors = tagColorsFor(water?.provenance?.dataKind, isPartial = waterIsPartial)
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Water",
                        icon = Icons.Filled.WaterDrop,
                        tag = waterTag,
                        tagBg = waterTagColors.first,
                        tagFg = waterTagColors.second,
                        primaryValue = water?.seaSurfaceTempC?.let { UnitConverter.formatTempValue(it, unitSystem, decimals = 1) } ?: "—",
                        unitLabel = unitSystem.tempUnitLabel,
                        subtitle = "SST · Quality: ${water?.waterQualityStatus?.label ?: "No reading"}",
                        footerLeft = water?.tempDepthNote ?: "Surface temp",
                        footerRight = water?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.WATER) },
                        isSampleData = snapshot?.isSampleData == true,
                    )
                }

                // Row 3: Marine & Weather
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val marineTag = marine?.provenance?.dataKind?.badgeLabel ?: "N/A"
                    val marineTagColors = tagColorsFor(marine?.provenance?.dataKind, isPartial = marine == null)
                    val activeAdvCount = report?.activeWarnings?.size ?: 0
                    val marineFooter = when {
                        marine?.warningFeedAvailable == false -> "No warning feed"
                        activeAdvCount == 1 -> "1 advisory"
                        activeAdvCount > 1 -> "$activeAdvCount advisories"
                        else -> "0 retrieved"
                    }
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Marine",
                        icon = Icons.Filled.Explore,
                        tag = marineTag,
                        tagBg = marineTagColors.first,
                        tagFg = marineTagColors.second,
                        primaryValue = marine?.currentSpeedMs?.let { UnitConverter.formatCurrentValue(it, unitSystem) } ?: "—",
                        unitLabel = unitSystem.windUnitLabel,
                        subtitle = marine?.currentDirectionDegrees?.let {
                            "Current ${UnitConverter.degreesToCompass(it)} (toward)"
                        } ?: "Current N/A",
                        footerLeft = marineFooter,
                        footerLeftColor = if (activeAdvCount > 0) cs.tertiary else cs.onSurfaceVariant,
                        footerRight = marine?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.MARINE) },
                        isSampleData = snapshot?.isSampleData == true,
                    )

                    val weatherTag = weather?.provenance?.dataKind?.badgeLabel ?: "N/A"
                    val weatherTagColors = tagColorsFor(weather?.provenance?.dataKind, isPartial = weather == null)
                    ConditionMetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Weather",
                        icon = Icons.Filled.WbSunny,
                        tag = weatherTag,
                        tagBg = weatherTagColors.first,
                        tagFg = weatherTagColors.second,
                        primaryValue = weather?.airTempC?.let { UnitConverter.formatTempValue(it, unitSystem) } ?: "—",
                        unitLabel = unitSystem.tempUnitLabel,
                        subtitle = "UV ${weather?.uvIndex?.roundToInt() ?: "—"} · ${weather?.precipitationProbabilityPercent ?: 0}% precip",
                        footerLeft = weather?.skyCondition ?: "Unavailable",
                        footerRight = weather?.provenance?.formatCompactAge(state.nowEpochMs) ?: "—",
                        onClick = { openSystem(IntelligenceSystemType.WEATHER) },
                        isSampleData = snapshot?.isSampleData == true,
                    )
                }
            }
        }

        // Section: Forecast Intelligence Summary Card (Sand tonal surface)
        if (report != null) {
            item(key = "forecast-summary-card") {
                val alpha = if (snapshot?.isSampleData == true) 0.5f else 1.0f
                Surface(
                    onClick = onNavigateForecast,
                    shape = RoundedCornerShape(16.dp),
                    color = extended.sand.copy(alpha = alpha),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = alpha)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).alpha(alpha),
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
                                Icon(
                                    imageVector = Icons.Filled.Timeline,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "${report.forecastResult.horizon.shortLabel} Forecast",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extended.onSand,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.surfaceContainerLowest,
                                border = BorderStroke(1.dp, cs.outlineVariant),
                            ) {
                                Text(
                                    text = report.forecastResult.generalTrend.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Text(
                            text = "${report.forecastResult.summary} Open 24h, 3-day, or 7-day timelines.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.onSand,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    selectedSystemForSheet?.let { assessment ->
        SourceDetailBottomSheet(
            assessment = assessment,
            timezoneId = tzId,
            unitSystem = unitSystem,
            onDismiss = { selectedSystemForSheet = null },
        )
    }
}

@Composable
private fun tagColorsFor(kind: DataKind?, isPartial: Boolean): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    if (isPartial) return extended.mixedContainer to extended.onMixedContainer
    return when (kind) {
        DataKind.OBSERVATION -> cs.secondaryContainer to cs.onSecondaryContainer
        DataKind.FORECAST -> extended.seaGlass to extended.onSeaGlass
        DataKind.MODEL_ESTIMATE -> cs.surfaceVariant to cs.onSurfaceVariant
        DataKind.USER_REPORTED, null -> extended.mixedContainer to extended.onMixedContainer
    }
}

@Composable
private fun ConditionMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector,
    tag: String,
    tagBg: Color,
    tagFg: Color,
    primaryValue: String,
    unitLabel: String,
    subtitle: String,
    footerLeft: String,
    footerLeftColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    footerRight: String,
    onClick: () -> Unit,
    isSampleData: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier.defaultMinSize(minHeight = 148.dp),
    ) {
        val alpha = if (isSampleData) 0.5f else 1.0f
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .alpha(alpha),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = cs.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                }
                ProvenancePill(label = tag, backgroundColor = tagBg, contentColor = tagFg)
            }

            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = primaryValue,
                        style = DisplayLargeMobileStyle,
                        color = cs.onSurface,
                    )
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = footerLeft,
                    style = MaterialTheme.typography.bodySmall,
                    color = footerLeftColor,
                    maxLines = 1,
                )
                Text(
                    text = footerRight,
                    style = MonoSmallStyle,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}
