package com.zoewave.probase.goswift.mobile.settings.ui

import com.zoewave.probase.goswift.data.caffeine.EveningCurfew
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.probase.goswift.data.ThemeMode
import com.zoewave.probase.goswift.data.caffeine.BodyMeasurementConverter
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import com.zoewave.probase.goswift.features.main.graphics.SplitRow
import com.zoewave.probase.goswift.features.main.graphics.isLargeText

private const val PRIVACY_POLICY_URL =
    "https://github.com/developerY/ProBase/blob/main/applications/goswift/Docs/PlayStore/Legal/PRIVACY_POLICY.md"

@Suppress("UNUSED_PARAMETER")
@Composable
fun SettingsUiRoute(
    onNavigateBack: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshHealthPermissions()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        viewModel.refreshHealthPermissions()
        val message = if (uiState.requiredHealthPermissions.isNotEmpty() &&
            grantedPermissions.containsAll(uiState.requiredHealthPermissions)
        ) {
            "Health Connect permissions granted"
        } else {
            "Health Connect permissions updated"
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun requestHealthPermissions() {
        val perms = uiState.requiredHealthPermissions
        if (perms.isNotEmpty() && !uiState.isHealthConnectConnected) {
            try {
                permissionLauncher.launch(perms)
                return
            } catch (_: Exception) {
                // Fall back to system Health Connect settings screen
            }
        }
        try {
            context.startActivity(
                Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Health Connect is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    LaunchedEffect(uiState.exportJsonPayload) {
        val payload = uiState.exportJsonPayload ?: return@LaunchedEffect
        viewModel.clearExportPayload()
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "GoSwift Caffeine Logs Export")
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "Export GoSwift Caffeine Logs").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open share sheet", Toast.LENGTH_SHORT).show()
        }
    }

    SettingsUiScreen(
        uiState = uiState,
        onUpdateThemeMode = viewModel::updateThemeMode,
        onUnitSystemSelected = viewModel::onUnitSystemSelected,
        onAgeChanged = viewModel::onAgeChanged,
        onWeightKgChanged = viewModel::onWeightKgChanged,
        onHeightCmChanged = viewModel::onHeightCmChanged,
        onApplySuggestedLimit = viewModel::onApplySuggestedLimit,
        onUpdateMicrodoseQuantum = { viewModel.updateMicrodoseQuantum(MicrodoseQuantum.fromMgText(it)) },
        onUpdateDailyLimitMg = viewModel::updateDailyLimitMg,
        onUpdateHalfLifeHours = viewModel::updateHalfLifeHours,
        onUpdateSleepThresholdMg = viewModel::updateSleepThresholdMg,
        onUpdateHydrationTargetMl = viewModel::updateHydrationTargetMl,
        onToggleCurfew = viewModel::toggleCurfew,
        onToggleOnDeviceInference = viewModel::toggleOnDeviceInference,
        onToggleHaptics = viewModel::toggleHaptics,
        onRequestHealthPermissions = ::requestHealthPermissions,
        onExportLog = viewModel::exportLogsAsJson,
        onDeleteAllLogs = viewModel::deleteAllLogs,
        onGenerateDebugData = viewModel::generateDebugData
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsUiScreen(
    uiState: SettingsUiState,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUnitSystemSelected: (MeasurementUnitSystem) -> Unit,
    onAgeChanged: (Int?) -> Unit,
    onWeightKgChanged: (Double?) -> Unit,
    onHeightCmChanged: (Double?) -> Unit,
    onApplySuggestedLimit: (Double, Int?) -> Unit,
    onUpdateMicrodoseQuantum: (String) -> Unit,
    onUpdateDailyLimitMg: (Double) -> Unit,
    onUpdateHalfLifeHours: (Double) -> Unit,
    onUpdateSleepThresholdMg: (Double) -> Unit,
    onUpdateHydrationTargetMl: (Int) -> Unit,
    onToggleCurfew: (Boolean) -> Unit,
    onToggleOnDeviceInference: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onRequestHealthPermissions: () -> Unit,
    onExportLog: () -> Unit,
    onDeleteAllLogs: () -> Unit,
    onGenerateDebugData: () -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete All Local Logs?") },
            text = {
                Text(
                    "This permanently deletes all caffeine (${uiState.loggedShotCount}), water (${uiState.loggedWaterCount}) and meal (${uiState.loggedMealCount}) entries stored in GoSwift on this device. Records previously written to Health Connect can be managed in Android Health Connect settings."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAllLogs()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        SplitRow {
            Column {
                Text(
                    text = "HUMMINGBIRD FUEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (uiState.onDeviceInferenceEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                CircleShape
                            )
                    )
                    Text(
                        text = if (uiState.onDeviceInferenceEnabled) "Trends Active" else "Trends Off",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Section 1: APPEARANCE
        SectionHeader("APPEARANCE", "Material 3")
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                val themeModes = listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.LIGHT to "Light"
                )
                if (isLargeText()) {
                    // Three segments side by side are too narrow for large labels
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        themeModes.forEach { (mode, label) ->
                            FilterChip(
                                selected = uiState.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                } else {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        themeModes.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = uiState.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = themeModes.size),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            }
        }

        // Section 2: PERSONAL REFERENCE CALCULATOR
        SectionHeader("REFERENCE LIMIT CALCULATOR", "Local Only")
        CalculatorProfileSection(
            profile = uiState.calculatorProfile,
            unitSystem = uiState.unitSystem,
            configuredDailyLimitMg = uiState.dailyLimitMg,
            suggestion = uiState.referenceSuggestion,
            onUnitSystemSelected = onUnitSystemSelected,
            onAgeChanged = onAgeChanged,
            onWeightKgChanged = onWeightKgChanged,
            onHeightCmChanged = onHeightCmChanged,
            onApplySuggestedLimit = onApplySuggestedLimit
        )

        // Section 3: PHARMACOKINETICS & DOSING
        SectionHeader("DOSING & PHARMACOKINETICS", "1-Compartment Decay")
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Daily Caffeine Limit (50..600 mg)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitRow {
                        Text(
                            text = "Daily Caffeine Limit",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.dailyLimitMg.roundToInt()} mg",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = uiState.dailyLimitMg.toFloat().coerceIn(50f, 600f),
                        onValueChange = { onUpdateDailyLimitMg(it.toDouble()) },
                        valueRange = 50f..600f
                    )
                }

                // Elimination Half-Life (2.0..10.0 h)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitRow {
                        Text(
                            text = "Elimination Half-Life",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f h", uiState.halfLifeHours),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Typical healthy adult range is 3.0–7.0 hours (default 5.0 h)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = uiState.halfLifeHours.toFloat().coerceIn(2f, 10f),
                        onValueChange = { onUpdateHalfLifeHours(it.toDouble()) },
                        valueRange = 2f..10f,
                        steps = 15
                    )
                }

                // Sleep Readiness Threshold (15..100 mg)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitRow {
                        Text(
                            text = "Sleep Readiness Threshold",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.sleepThresholdMg.roundToInt()} mg",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Estimated remaining caffeine level below which sleep readiness is reached",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = uiState.sleepThresholdMg.toFloat().coerceIn(15f, 100f),
                        onValueChange = { onUpdateSleepThresholdMg(it.toDouble()) },
                        valueRange = 15f..100f,
                        steps = 16
                    )
                }

                // Daily Hydration Target (1500..4000 mL)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitRow {
                        Text(
                            text = "Daily Hydration Goal",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = BodyMeasurementConverter.formatVolume(
                                uiState.hydrationTargetMl,
                                uiState.unitSystem
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = uiState.hydrationTargetMl.toFloat().coerceIn(1500f, 4000f),
                        onValueChange = { onUpdateHydrationTargetMl(it.roundToInt()) },
                        valueRange = 1500f..4000f
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Microdose Quantum
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SplitRow {
                        Text(
                            text = "Quick Microdose Preset",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${uiState.microdoseQuantum.mgText} quick-add",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    MicrodoseQuantum.entries.chunked(if (isLargeText()) 2 else 4).forEach { quantums ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            quantums.forEach { quantum ->
                                QuantumChip(
                                    label = quantum.label,
                                    selected = uiState.microdoseQuantum == quantum,
                                    onClick = { onUpdateMicrodoseQuantum(quantum.mgText) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Evening Curfew Guardrail",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Marks drinks that are estimated to keep you above your sleep threshold at ${EveningCurfew.START_LABEL}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.curfewEnabled,
                        onCheckedChange = onToggleCurfew
                    )
                }
            }
        }

        // Section 4: PRIVACY, TREND SUMMARY & HEALTH CONNECT
        SectionHeader("PRIVACY & INTEGRATIONS", "On-Device")
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "On-Device Trend Advisory",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "Deterministic 7-day caffeine pacing summary computed locally on your device",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.onDeviceInferenceEnabled,
                        onCheckedChange = onToggleOnDeviceInference
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Tactile Haptic Feedback",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Vibrates briefly when you log caffeine, water, or a meal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Android Health Connect",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        val hcStatus = when {
                            uiState.isHealthConnectConnected -> "Authorized (${uiState.grantedHealthPermissionCount} permissions)"
                            uiState.hasPartialHealthConnect -> "Partial access (${uiState.grantedHealthPermissionCount} permissions)"
                            else -> "Optional • Sleep, HR, HRV, Steps, Nutrition & Hydration"
                        }
                        Text(
                            text = hcStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestHealthPermissions,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Manage", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Local Sandbox & Privacy Wall",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Health Connect records and calculator profile measurements never leave your device.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section 5: DATA PORTABILITY, DELETION & DISCLAIMER
        SectionHeader("DATA & WELLNESS DISCLOSURE", "${uiState.loggedShotCount} Logs")
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onExportLog,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Export Caffeine Logs (JSON)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = true },
                    enabled = uiState.hasLocalLogs,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = if (uiState.hasLocalLogs) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Delete All Local Logs",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (uiState.hasLocalLogs) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (com.zoewave.probase.goswift.mobile.settings.BuildConfig.DEBUG) {
                    OutlinedButton(
                        onClick = onGenerateDebugData,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Generate 3 Weeks of Seed Data (Debug)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "General Wellness Disclaimer: GoSwift provides informational estimates based on standard pharmacokinetic decay formulas for general lifestyle tracking only. Values are not medical advice and do not reflect actual physiological concentrations.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrivacyPolicyLink()

                Text(
                    text = "GoSwift v0.1.0-alpha01 (Open Testing)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String) {
    SplitRow {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun RowScope.QuantumChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PrivacyPolicyLink() {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { uriHandler.openUri(PRIVACY_POLICY_URL) },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Privacy Policy",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}
