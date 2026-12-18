package com.zoewave.probase.seacatz.mobile.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzUiState
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.UnitConverter
import com.seacatz.core.domain.model.WaterQualityStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SafetyScreen(
    state: SeaCatzUiState,
    onToggleChecklistItem: (String, Boolean) -> Unit,
    onSaveTripPlan: (String, String) -> Unit,
    onClearTripPlan: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    val context = LocalContext.current
    val report = state.brainReport
    val location = state.activeLocation
    val tzId = location?.timezoneId ?: "UTC"
    val zone = remember(tzId) { runCatching { ZoneId.of(tzId) }.getOrDefault(ZoneId.of("UTC")) }
    val validFmt = remember { DateTimeFormatter.ofPattern("HH:mm zzz") }

    var showReminderDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Section 1: Official Warnings (Strict: never say "All clear" when empty or unavailable)
        item(key = "official-warnings") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Official warnings", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)

                val warnings = report?.activeWarnings.orEmpty()
                val feedAvailable = report?.warningFeedAvailable ?: false

                if (warnings.isNotEmpty()) {
                    warnings.forEach { warning ->
                        val validUntilText = Instant.ofEpochMilli(warning.validUntilEpochMs)
                            .atZone(zone)
                            .format(validFmt)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.tertiaryContainer,
                            border = BorderStroke(1.dp, cs.tertiary),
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
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = cs.onTertiaryContainer,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = warning.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onTertiaryContainer,
                                        )
                                    }
                                    ProvenancePill(
                                        label = warning.severity.badgeLabel,
                                        backgroundColor = cs.tertiary,
                                        contentColor = cs.onTertiary,
                                    )
                                }

                                Text(
                                    text = warning.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onTertiaryContainer,
                                )

                                HorizontalDivider(thickness = 1.dp, color = cs.tertiary)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Valid until $validUntilText",
                                        style = MonoSmallStyle,
                                        color = cs.onTertiaryContainer,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(warning.sourceUrl)),
                                                    )
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Official source",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                textDecoration = TextDecoration.Underline,
                                            ),
                                            color = cs.onTertiaryContainer,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open official warning source",
                                            tint = cs.onTertiaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(22.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (feedAvailable) "No active warnings retrieved" else "No warning feed supplied",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "Absence of retrieved warnings is not an all-clear. Always check national meteorological and coastguard notices before entering the water.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Water Quality Advisory (Explicit missing-feed behavior)
        item(key = "water-quality-banner") {
            val water = state.snapshot?.water
            val hasReading = water != null && water.waterQualityStatus != WaterQualityStatus.NO_READING
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = cs.secondary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (hasReading) {
                                "Water quality: ${water!!.waterQualityStatus.label}"
                            } else {
                                "Water quality: No reading supplied"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = water?.waterQualityNote
                                ?: "No recent municipal sample was retrieved for ${location?.name ?: "this location"}. Absence of an advisory is not confirmation of water quality.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Section 3: Local Hazards & Offline Ready Guide
        item(key = "local-hazards") {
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
                        Text("Local hazards", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        ProvenancePill(
                            label = "Offline ready",
                            backgroundColor = extended.seaGlass,
                            contentColor = extended.onSeaGlass,
                        )
                    }

                    val hazards = location?.localHazards.orEmpty()
                    if (hazards.isEmpty()) {
                        Text(
                            text = "• No verified local hazard notes stored for this location. Inspect shoreline in person.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        hazards.forEach { hazard ->
                            Text("• $hazard", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Section 4: Sport-Specific Preparation Checklist (Persisted in Room)
        item(key = "prep-checklist") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${state.preferences.selectedActivity.displayName} prep checklist",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    state.checklist.entries.forEach { (itemLabel, isChecked) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onToggleChecklistItem(itemLabel, !isChecked) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleChecklistItem(itemLabel, it) },
                                colors = CheckboxDefaults.colors(checkedColor = cs.primary),
                            )
                            Text(
                                text = itemLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Section 5: Trip Plan & Check-in Reminder (Sand card)
        item(key = "trip-checkin") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.sand,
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
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text("Trip check-in reminder", style = MaterialTheme.typography.titleMedium, color = extended.onSand)
                            Text(
                                text = "Optional local reminder; no background tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.onSand,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    state.activeTripPlan?.let { plan ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Active plan · Return ${plan.plannedReturnTimeLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = "${plan.locationName} (${plan.activity.displayName}) · ${plan.buddyContactNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = onClearTripPlan) {
                                    Text("Clear")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val locName = location?.name ?: "Coastal Spot"
                                val coords = location?.let { UnitConverter.formatCoordinates(it.latitude, it.longitude) } ?: ""
                                val returnTime = state.activeTripPlan?.plannedReturnTimeLabel ?: "TBD"
                                val shareText = buildString {
                                    append("SeaCatz Trip Plan\n")
                                    append("Spot: $locName ($coords)\n")
                                    append("Sport: ${state.preferences.selectedActivity.displayName}\n")
                                    append("Planned check-in: $returnTime\n")
                                    append("Note: SeaCatz is not a rescue or tracking service.")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "SeaCatz Trip Plan — $locName")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share trip plan"))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = cs.surfaceContainerLowest),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Share plan", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                        }
                        Button(
                            onClick = { showReminderDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Set reminder", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Concise Safety Disclaimer (Spec Section 13.3)
        item(key = "safety-disclaimer") {
            Text(
                text = "SeaCatz is not a certified marine navigation system, safety authority, or rescue service. Follow local authorities, lifeguards, and official marine products.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showReminderDialog) {
        var returnTime by remember { mutableStateOf(state.activeTripPlan?.plannedReturnTimeLabel ?: "18:30 CET") }
        var buddyNote by remember { mutableStateOf(state.activeTripPlan?.buddyContactNote ?: "Text shore buddy on exit") }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Set local check-in reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Stored locally on this device only. No background location tracking is enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = returnTime,
                        onValueChange = { returnTime = it },
                        label = { Text("Planned return / check-in time") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = buddyNote,
                        onValueChange = { buddyNote = it },
                        label = { Text("Buddy / exit note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveTripPlan(returnTime, buddyNote)
                        showReminderDialog = false
                    },
                ) {
                    Text("Save plan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
// No warning feed supplied
