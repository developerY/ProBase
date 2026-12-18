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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.ActivityStatusBadge
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzUiState
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ActivityAssessmentState
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.data.seed.CoastalBaselineCatalog
import kotlin.math.roundToInt

@Composable
fun OceanMapScreen(
    state: SeaCatzUiState,
    onInspectSpot: (String) -> Unit,
    onSelectSpotAndNavigateForecast: (String) -> Unit,
    onSelectSpotAndNavigateBrain: (String) -> Unit,
    onOpenAddPinDialog: () -> Unit,
    onRequestLocationPermission: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    val unitSystem = state.preferences.unitSystem

    var searchQuery by remember { mutableStateOf("") }
    var filterVerifiedOnly by remember { mutableStateOf(false) }
    var showWarningOverlay by remember { mutableStateOf(true) }
    var showLocationRationaleDialog by remember { mutableStateOf(false) }

    val filteredLocations = remember(state.locations, searchQuery, filterVerifiedOnly) {
        state.locations.filter { loc ->
            val matchesVerified = !filterVerifiedOnly || loc.isVerified
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                loc.name.lowercase().contains(q) ||
                loc.region.lowercase().contains(q) ||
                loc.country.lowercase().contains(q) ||
                UnitConverter.formatCoordinates(loc.latitude, loc.longitude).lowercase().contains(q)
            matchesVerified && matchesQuery
        }
    }

    val inspectedLocation = state.mapInspectedLocation ?: filteredLocations.firstOrNull() ?: state.activeLocation
    val inspectedSnapshot = remember(inspectedLocation, state.snapshot) {
        if (inspectedLocation == null) {
            null
        } else if (state.snapshot?.location?.id == inspectedLocation.id) {
            state.snapshot
        } else {
            CoastalBaselineCatalog.baselineSnapshotFor(inspectedLocation, state.nowEpochMs)
        }
    }

    val activeWarningCount = state.brainReport?.activeWarnings?.size ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Search bar + Filter chips
        item(key = "search-and-filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search coast, spot, or coordinates",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                                cursorBrush = SolidColor(cs.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        IconButton(
                            onClick = { showLocationRationaleDialog = true },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Use current location",
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Surface(
                            shape = CircleShape,
                            color = cs.primary,
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.preferences.selectedActivity.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onPrimary,
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = { filterVerifiedOnly = !filterVerifiedOnly },
                            shape = CircleShape,
                            color = if (filterVerifiedOnly) cs.secondaryContainer else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (filterVerifiedOnly) cs.secondary else cs.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Verified spots",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (filterVerifiedOnly) cs.onSecondaryContainer else cs.onSurface,
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = { showWarningOverlay = !showWarningOverlay },
                            shape = CircleShape,
                            color = if (showWarningOverlay) cs.tertiaryContainer else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (showWarningOverlay) cs.tertiary else cs.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (activeWarningCount > 0) "$activeWarningCount active warning" else "Warning layer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showWarningOverlay) cs.onTertiaryContainer else cs.onSurface,
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = onOpenAddPinDialog,
                            shape = CircleShape,
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(16.dp))
                                Text("Drop pin", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // Interactive Coastal Map Viewport (faithful to ocean_map_explore/code.html)
        item(key = "coastal-map-viewport") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.seaGlass,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Ocean background
                        drawRect(color = extended.seaGlass)

                        // Official Warning Boundary Overlay (Strait of Gibraltar)
                        if (showWarningOverlay) {
                            val warnPath = Path().apply {
                                moveTo(0f, h * 0.61f)
                                quadraticTo(w * 0.42f, h * 0.50f, w, h * 0.68f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(path = warnPath, color = cs.tertiaryContainer.copy(alpha = 0.6f))
                            drawPath(
                                path = warnPath,
                                color = cs.tertiary,
                                style = Stroke(
                                    width = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                                ),
                            )
                        }

                        // Coastline (Sand)
                        val landPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h * 0.34f)
                            quadraticTo(w * 0.75f, h * 0.44f, w * 0.57f, h * 0.36f)
                            quadraticTo(w * 0.36f, h * 0.27f, w * 0.19f, h * 0.41f)
                            quadraticTo(w * 0.08f, h * 0.50f, 0f, h * 0.45f)
                            close()
                        }
                        drawPath(path = landPath, color = extended.sand)
                        drawPath(path = landPath, color = cs.outlineVariant, style = Stroke(width = 3f))

                        // Station Distance Dashed Line
                        drawLine(
                            color = cs.onSurfaceVariant,
                            start = Offset(w * 0.35f, h * 0.36f),
                            end = Offset(w * 0.60f, h * 0.48f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                        )
                    }

                    // Map Legend Overlay (Top Left)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(cs.primary))
                            Text("Verified", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            Spacer(Modifier.width(4.dp))
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(cs.secondary))
                            Text("User pin", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                        }
                    }

                    // Interactive Coastal Pins (48dp touch targets)
                    val losLances = filteredLocations.firstOrNull { it.id == "los-lances-norte" }
                    if (losLances != null) {
                        MapSpotPin(
                            label = "Los Lances",
                            isVerified = true,
                            isSelected = inspectedLocation?.id == losLances.id,
                            modifier = Modifier.offset(x = 76.dp, y = 74.dp),
                            onClick = { onInspectSpot(losLances.id) },
                        )
                    }

                    val valdevaqueros = filteredLocations.firstOrNull { it.id == "valdevaqueros" }
                    if (valdevaqueros != null) {
                        MapSpotPin(
                            label = "Valdevaqueros",
                            isVerified = true,
                            isSelected = inspectedLocation?.id == valdevaqueros.id,
                            modifier = Modifier.offset(x = 200.dp, y = 48.dp),
                            onClick = { onInspectSpot(valdevaqueros.id) },
                        )
                    }

                    val userPin = filteredLocations.firstOrNull { !it.isVerified }
                    if (userPin != null) {
                        MapSpotPin(
                            label = "My Pin",
                            isVerified = false,
                            isSelected = inspectedLocation?.id == userPin.id,
                            modifier = Modifier.offset(x = 174.dp, y = 128.dp),
                            onClick = { onInspectSpot(userPin.id) },
                        )
                    }

                    // Warning Zone Label (Bottom Right)
                    if (showWarningOverlay) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.tertiaryContainer,
                            border = BorderStroke(1.dp, cs.tertiary),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "AEMET Warning Zone",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Location Detail Sheet Card
        if (inspectedLocation != null) {
            item(key = "spot-detail-card") {
                val windText = inspectedSnapshot?.wind?.let { w ->
                    val spd = w.sustainedSpeedMs?.let { UnitConverter.formatSpeedValue(it, unitSystem) } ?: "—"
                    val dir = w.directionDegrees?.let { UnitConverter.degreesToCompass(it) } ?: ""
                    "$spd ${unitSystem.windUnitLabel} $dir".trim()
                } ?: "N/A"
                val waveText = inspectedSnapshot?.wave?.let { wv ->
                    val h = wv.significantHeightMeters?.let { UnitConverter.formatHeightValue(it, unitSystem) } ?: "—"
                    val p = wv.dominantPeriodSeconds?.let { "${it.roundToInt()} s" } ?: ""
                    "$h ${unitSystem.waveUnitLabel} · $p".trim()
                } ?: "N/A"
                val tideText = inspectedSnapshot?.tidal?.let { td ->
                    val h = td.waterLevelMeters?.let { UnitConverter.formatHeightValue(it, unitSystem) } ?: "—"
                    "$h ${unitSystem.waveUnitLabel} ${td.phase.label}"
                } ?: "N/A"

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ProvenancePill(
                                        label = if (inspectedLocation.isVerified) "VERIFIED LAUNCH" else "USER PIN · UNVERIFIED",
                                        backgroundColor = if (inspectedLocation.isVerified) extended.seaGlass else extended.mixedContainer,
                                        contentColor = if (inspectedLocation.isVerified) extended.onSeaGlass else extended.onMixedContainer,
                                    )
                                    Text(
                                        text = inspectedLocation.gridResolutionLabel ?: "Modeled 0.08° grid",
                                        style = MonoSmallStyle,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = inspectedLocation.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "${UnitConverter.formatCoordinates(inspectedLocation.latitude, inspectedLocation.longitude)} · ${inspectedLocation.locationType.displayName}",
                                    style = MonoSmallStyle,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            ActivityStatusBadge(
                                state = state.brainReport?.assessmentState ?: ActivityAssessmentState.FAVORABLE,
                            )
                        }

                        // 3-column mini metrics strip
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Wind", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text(windText, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Waves", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text(waveText, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Tide", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text(tideText, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Access & local restrictions", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Text(
                                text = inspectedLocation.accessNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSelectSpotAndNavigateForecast(inspectedLocation.id) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Forecast", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                            }
                            Button(
                                onClick = { onSelectSpotAndNavigateBrain(inspectedLocation.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Brain", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Accessible List Alternative for all coastal spots (Spec Section 12)
        item(key = "accessible-spot-list") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Coastal directory (${filteredLocations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                )
                filteredLocations.forEach { loc ->
                    val selected = loc.id == inspectedLocation?.id
                    Surface(
                        onClick = { onInspectSpot(loc.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loc.name, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text(
                                    "${loc.region}, ${loc.country} · ${UnitConverter.formatCoordinates(loc.latitude, loc.longitude)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            ProvenancePill(
                                label = if (loc.isVerified) "VERIFIED" else "USER PIN",
                                backgroundColor = if (loc.isVerified) extended.seaGlass else extended.mixedContainer,
                                contentColor = if (loc.isVerified) extended.onSeaGlass else extended.onMixedContainer,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showLocationRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showLocationRationaleDialog = false },
            title = { Text("Use current location once?") },
            text = {
                Text(
                    "SeaCatz only checks your approximate foreground location when you ask to find nearby coastal spots. " +
                        "No background tracking is used, and you can always search or drop pins manually without granting permission.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLocationRationaleDialog = false
                        onRequestLocationPermission()
                    },
                ) {
                    Text("Allow once")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationRationaleDialog = false }) {
                    Text("Keep manual")
                }
            },
        )
    }
}

@Composable
private fun MapSpotPin(
    label: String,
    isVerified: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val bg = when {
        isSelected && isVerified -> cs.primary
        !isVerified -> cs.secondaryContainer
        else -> cs.surfaceContainerLowest
    }
    val fg = when {
        isSelected && isVerified -> cs.onPrimary
        !isVerified -> cs.onSecondaryContainer
        else -> cs.onSurface
    }
    val border = when {
        isSelected && isVerified -> cs.surfaceContainerLowest
        !isVerified -> cs.secondary
        else -> cs.outlineVariant
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isVerified) Icons.Filled.Verified else Icons.Filled.PushPin,
                contentDescription = null,
                tint = if (isVerified && !isSelected) cs.primary else fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}
