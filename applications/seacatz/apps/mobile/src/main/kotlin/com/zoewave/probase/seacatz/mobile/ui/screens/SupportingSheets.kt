package com.zoewave.probase.seacatz.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ActivityType
import com.seacatz.core.domain.model.CoastalLocation
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.UnitSystem
import com.seacatz.core.domain.repository.ThemeMode
import com.seacatz.core.domain.repository.UserPreferences

/**
 * Spec Section 6.3 A: Onboarding and location setup without forcing account creation or location permission.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    locations: List<CoastalLocation>,
    onComplete: (locationId: String, activity: ActivityType, unitSystem: UnitSystem) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current

    var selectedLocationId by remember { mutableStateOf(locations.firstOrNull()?.id ?: "los-lances-norte") }
    var selectedActivity by remember { mutableStateOf(ActivityType.WING_FOILING) }
    var selectedUnitSystem by remember { mutableStateOf(UnitSystem.NAUTICAL_METRIC) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProvenancePill(
                    label = "NO ACCOUNT REQUIRED",
                    backgroundColor = extended.seaGlass,
                    contentColor = extended.onSeaGlass,
                )
                Text(
                    text = "SeaCatz Coastal Intelligence",
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onSurface,
                )
                Text(
                    text = "Understand the ocean. Understand your sport. Make better decisions.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        // Step 1: Choose starting coastal location manually (no OS location permission required)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Choose a coastal spot (manual selection)", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text(
                    text = "Location permission is strictly optional. You can switch spots or drop custom pins anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                locations.take(4).forEach { loc ->
                    val selected = loc.id == selectedLocationId
                    Surface(
                        onClick = { selectedLocationId = loc.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(loc.name, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text("${loc.region}, ${loc.country}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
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

        // Step 2: Favorite water sport
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. Select a primary water sport", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActivityType.entries.forEach { sport ->
                        val selected = sport == selectedActivity
                        Surface(
                            onClick = { selectedActivity = sport },
                            shape = CircleShape,
                            color = if (selected) cs.primary else cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = sport.shortName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) cs.onPrimary else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Step 3: Units
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. Preferred measurement units", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                UnitSystem.entries.forEach { unit ->
                    val selected = unit == selectedUnitSystem
                    Surface(
                        onClick = { selectedUnitSystem = unit },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = unit.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }

        // Safety & Estimates Disclosure (Spec Section 6.3 A & 13.3)
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extended.sand,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Forecasts are estimates and data coverage varies by coast. SeaCatz is not a safety authority or navigation chart; suitability assessments are guidance only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.onSand,
                    )
                }
            }
        }

        item {
            Button(
                onClick = { onComplete(selectedLocationId, selectedActivity, selectedUnitSystem) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
            ) {
                Text("Open Ocean Dashboard", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerBottomSheet(
    locations: List<CoastalLocation>,
    activeLocationId: String?,
    onSelectLocation: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteUserPin: (String) -> Unit,
    onOpenAddPin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current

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
                Text("Coastal locations", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAddPin()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                ) {
                    Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Add pin")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(locations, key = { it.id }) { loc ->
                    val isSelected = loc.id == activeLocationId
                    Surface(
                        onClick = {
                            onSelectLocation(loc.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) cs.secondaryContainer.copy(alpha = 0.4f) else cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (isSelected) cs.primary else cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(loc.name, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                    ProvenancePill(
                                        label = if (loc.isVerified) "VERIFIED" else "USER PIN",
                                        backgroundColor = if (loc.isVerified) extended.seaGlass else extended.mixedContainer,
                                        contentColor = if (loc.isVerified) extended.onSeaGlass else extended.onMixedContainer,
                                    )
                                }
                                Text(
                                    text = "${loc.region} · ${UnitConverter.formatCoordinates(loc.latitude, loc.longitude)}",
                                    style = MonoSmallStyle,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleFavorite(loc.id) }) {
                                    Icon(
                                        imageVector = if (loc.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Toggle favorite",
                                        tint = cs.primary,
                                    )
                                }
                                if (!loc.isVerified) {
                                    IconButton(onClick = { onDeleteUserPin(loc.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete user pin",
                                            tint = cs.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddUserPinDialog(
    onSave: (name: String, region: String, lat: Double, lon: Double, timezoneId: String, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Tarifa, Cádiz") }
    var latText by remember { mutableStateOf("36.04") }
    var lonText by remember { mutableStateOf("-5.65") }
    var timezoneId by remember { mutableStateOf("Europe/Madrid") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save custom user pin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Custom pins are labeled USER PIN · UNVERIFIED and do not imply legal launch access or hazard clearance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Pin name") },
                    placeholder = { Text("e.g. Bolonia Cove") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it },
                    label = { Text("Region") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Lat") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Lon") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = timezoneId,
                    onValueChange = { timezoneId = it },
                    label = { Text("IANA Timezone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Local notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        errorMsg = "Enter valid WGS84 coordinates (lat -90..90, lon -180..180)."
                        return@Button
                    }
                    onSave(name.ifBlank { "My Coastal Pin" }, region, lat, lon, timezoneId.ifBlank { "UTC" }, notes)
                    onDismiss()
                },
            ) {
                Text("Save pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    preferences: UserPreferences,
    onUpdateUnitSystem: (UnitSystem) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLowest,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text("Settings & data sources", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
            }

            // Units
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Display units (SI canonical internally)", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    UnitSystem.entries.forEach { unit ->
                        val selected = unit == preferences.unitSystem
                        Surface(
                            onClick = { onUpdateUnitSystem(unit) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = unit.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            // Theme
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Display theme", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == preferences.themeMode
                        Surface(
                            onClick = { onUpdateThemeMode(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) cs.secondaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            // Data Sources & Attribution
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Data providers & attribution", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("• Open-Meteo Marine & Weather Forecast APIs (0.08° marine grid, not for coastal navigation).", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text("• AEMET / Regional Meteorological Agencies (official coastal advisories where supported).", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text("• Privacy: Coordinates are sent to Open-Meteo only when refreshing a selected coastal location. No background tracking or movement history is stored.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            // Cache Management & Version
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Clear cached ocean snapshots")
                    }
                    HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
                    Text(
                        text = "SeaCatz Android v0.3.0 · Deterministic Brain Engine v0.2.0",
                        style = MonoSmallStyle,
                        color = cs.onSurfaceVariant,
                    )
                    Text(
                        text = "Safety disclaimer: SeaCatz provides guidance only and is not a certified marine navigation tool or safety clearance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
