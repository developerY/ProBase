package com.zoewave.probase.seacatz.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ActivityAssessmentState
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.DataKind
import com.seacatz.core.domain.model.MarineWarning
import com.seacatz.core.domain.model.OceanSnapshot
import com.seacatz.core.domain.model.SystemAssessment
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class SeaCatzDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    MAP("map", "Map", Icons.Filled.Map, Icons.Outlined.Map),
    FORECAST("forecast", "Forecast", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    BRAIN("brain", "Brain", Icons.Filled.Psychology, Icons.Outlined.Psychology),
    SAFETY("safety", "Safety", Icons.Filled.HealthAndSafety, Icons.Outlined.HealthAndSafety),
}

@Composable
fun SeaCatzTopHeader(
    location: CoastalLocation?,
    snapshot: OceanSnapshot?,
    nowEpochMs: Long,
    isRefreshing: Boolean,
    onLocationClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val extended = LocalSeaCatzColors.current
    val cs = MaterialTheme.colorScheme
    val zone = runCatching { ZoneId.of(location?.timezoneId ?: "UTC") }.getOrDefault(ZoneId.of("UTC"))
    val tzShort = Instant.ofEpochMilli(nowEpochMs).atZone(zone).format(DateTimeFormatter.ofPattern("zzz"))

    val dataStatusLabel = when {
        snapshot == null -> "NO DATA"
        snapshot.isCachedOffline -> "CACHED"
        snapshot.isPartial -> "PARTIAL"
        snapshot.wind?.provenance?.dataKind == DataKind.OBSERVATION -> "LIVE + MODEL"
        else -> "MODEL + FCST"
    }
    val statusBg = when {
        snapshot == null || snapshot.isCachedOffline || snapshot.isPartial -> extended.mixedContainer
        else -> extended.seaGlass
    }
    val statusFg = when {
        snapshot == null || snapshot.isCachedOffline || snapshot.isPartial -> extended.onMixedContainer
        else -> extended.onSeaGlass
    }
    val ageText = snapshot?.let {
        val diffMin = ((nowEpochMs - it.retrievedAtEpochMs).coerceAtLeast(0L)) / 60_000L
        val prefix = if (it.isCachedOffline) "Cached" else "Updated"
        when {
            diffMin < 1 -> "$prefix just now"
            diffMin < 60 -> "$prefix ${diffMin}m ago"
            else -> "$prefix ${diffMin / 60}h ago"
        }
    } ?: "No readings yet"

    Surface(
        color = cs.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onLocationClick)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = location?.name ?: "Select coastal spot",
                                style = MaterialTheme.typography.headlineMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = "Change coastal location",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (location != null) {
                            Text(
                                text = "${location.region} · ${location.country} ($tzShort)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (location?.isFavorite == true) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (location?.isFavorite == true) "Saved to favorites" else "Save to favorites",
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.primary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh ocean readings",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings and data sources",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Global Data Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = dataStatusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusFg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Text(
                        text = ageText,
                        style = MonoSmallStyle,
                        color = cs.onSurfaceVariant,
                    )
                }
                if (location != null) {
                    Text(
                        text = UnitConverter.formatCoordinates(location.latitude, location.longitude),
                        style = MonoSmallStyle,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
    HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
}

@Composable
fun SeaCatzBottomNavBar(
    currentDestination: SeaCatzDestination,
    hasActiveWarning: Boolean,
    onNavigate: (SeaCatzDestination) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SeaCatzDestination.entries.forEach { dest ->
                    val selected = dest == currentDestination
                    val isSafetyAlert = dest == SeaCatzDestination.SAFETY && hasActiveWarning
                    val itemColor = when {
                        isSafetyAlert -> cs.tertiary
                        selected -> cs.primary
                        else -> cs.onSurfaceVariant
                    }
                    val pillBg = when {
                        selected && isSafetyAlert -> cs.tertiaryContainer
                        selected -> cs.secondaryContainer
                        else -> Color.Transparent
                    }
                    val iconTint = when {
                        selected && isSafetyAlert -> cs.onTertiaryContainer
                        selected -> cs.onSecondaryContainer
                        isSafetyAlert -> cs.tertiary
                        else -> cs.onSurfaceVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(dest) }
                            .padding(vertical = 4.dp)
                            .semantics {
                                contentDescription = if (isSafetyAlert) {
                                    "${dest.label}, active official warning"
                                } else {
                                    dest.label
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillBg)
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                            if (isSafetyAlert) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(cs.tertiary),
                                )
                            }
                        }
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = itemColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialWarningBanner(
    warning: MarineWarning,
    timezoneId: String,
    ctaLabel: String,
    subtitleOverride: String? = null,
    onActionClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("UTC"))
    val validStr = Instant.ofEpochMilli(warning.validUntilEpochMs)
        .atZone(zone)
        .format(DateTimeFormatter.ofPattern("HH:mm zzz"))

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.tertiaryContainer,
        border = BorderStroke(1.dp, cs.tertiary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Official warning",
                    tint = cs.onTertiaryContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = warning.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onTertiaryContainer,
                    )
                    Text(
                        text = subtitleOverride ?: "${warning.affectedArea} · Valid until $validStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onTertiaryContainer,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.tertiary,
                    contentColor = cs.onTertiary,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(text = ctaLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun ActivityStatusBadge(
    state: ActivityAssessmentState,
    modifier: Modifier = Modifier,
) {
    val extended = LocalSeaCatzColors.current
    val cs = MaterialTheme.colorScheme

    val (bg, fg, icon) = when (state) {
        ActivityAssessmentState.FAVORABLE -> Triple(extended.favorableContainer, extended.onFavorableContainer, Icons.Filled.CheckCircle)
        ActivityAssessmentState.MIXED -> Triple(extended.mixedContainer, extended.onMixedContainer, Icons.Filled.Contrast)
        ActivityAssessmentState.UNFAVORABLE -> Triple(cs.errorContainer, cs.onErrorContainer, Icons.Filled.Cancel)
        ActivityAssessmentState.INSUFFICIENT_DATA,
        ActivityAssessmentState.RULES_NOT_CONFIGURED -> Triple(cs.surfaceVariant, cs.onSurfaceVariant, Icons.AutoMirrored.Filled.Help)
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = state.badgeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
        )
    }
}

@Composable
fun ProvenancePill(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceDetailBottomSheet(
    assessment: SystemAssessment,
    timezoneId: String,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("UTC"))
    val fmt = DateTimeFormatter.ofPattern("dd MMM HH:mm zzz")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = assessment.system.displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onSurface,
                )
                ProvenancePill(
                    label = assessment.provenance?.dataKind?.badgeLabel ?: assessment.health.label.uppercase(),
                    backgroundColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                )
            }

            Text(
                text = assessment.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurface,
            )

            assessment.provenance?.let { prov ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProvenanceRow("Provider", prov.providerName)
                        ProvenanceRow("Model / Station", prov.modelOrStation)
                        ProvenanceRow("Data kind", prov.dataKind.displayName)
                        ProvenanceRow("Quality", prov.qualityStatus.label)
                        ProvenanceRow("Valid time", Instant.ofEpochMilli(prov.validAtEpochMs).atZone(zone).format(fmt))
                        ProvenanceRow("Retrieved", Instant.ofEpochMilli(prov.retrievedAtEpochMs).atZone(zone).format(fmt))
                        prov.distanceKm?.let { ProvenanceRow("Station distance", UnitConverter.formatDistance(it, unitSystem)) }
                        prov.spatialResolution?.let { ProvenanceRow("Resolution", it) }
                    }
                }
            }

            if (assessment.findings.isNotEmpty()) {
                Text("Domain findings", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                assessment.findings.forEach { finding ->
                    Text("• $finding", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }

            if (assessment.missingMetrics.isNotEmpty()) {
                Text("Missing metrics", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text(
                    text = assessment.missingMetrics.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalSeaCatzColors.current.mixed,
                )
            }

            if (assessment.caveats.isNotEmpty()) {
                Text("Limitations & caveats", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                assessment.caveats.forEach { caveat ->
                    Text("• $caveat", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ProvenanceRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
    }
}
