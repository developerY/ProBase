package com.zoewave.probase.seaweed.mobile.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.probase.features.ai.configuration.ui.AiConfigurationCard
import com.zoewave.probase.seaweed.mobile.settings.BuildConfig
import com.zoewave.probase.seaweed.mobile.settings.R
import com.zoewave.probase.seaweed.model.SeaweedThemeConfig
import com.zoewave.probase.seaweed.model.ThemeMode
import com.zoewave.probase.seaweed.model.UserSettings
import com.zoewave.probase.seaweed.model.navigation.SeaweedDestination

private const val PRIVACY_POLICY_URL = "https://github.com/developerY/ProBase/blob/main/applications/seaweed/docs/legal/PrivacyPolicy.md"

@Composable
fun SettingsUiRoute(
    navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onEvent = { event ->
            if (event is SettingsUiEvent.NavigateTo) {
                navTo(event.destination)
            } else {
                viewModel.onEvent(event)
            }
        },
        navTo = navTo,
        modifier = modifier
    )
}

@Composable
internal fun SettingsUiRoute(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsScreen(
        uiState = uiState,
        onEvent = onEvent,
        navTo = navTo,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    @Suppress("UNUSED_PARAMETER") navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage = (uiState as? SettingsUiState.Success)?.statusMessage

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onEvent(SettingsUiEvent.ConsumeStatusMessage)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_title)) })
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { padding ->
        when (uiState) {
            SettingsUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is SettingsUiState.Success -> {
                SettingsContent(
                    uiState = uiState,
                    onEvent = onEvent,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun SettingsContent(
    uiState: SettingsUiState.Success,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val uriHandler = LocalUriHandler.current
    var showClearDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onEvent(SettingsUiEvent.ExportJsonToUri(uri))
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onEvent(SettingsUiEvent.ExportCsvToUri(uri))
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onEvent(SettingsUiEvent.ImportJsonFromUri(uri))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_income))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                OutlinedTextField(
                    value = settings.monthlyIncome.toString(),
                    onValueChange = {
                        val income = it.toDoubleOrNull() ?: 0.0
                        onEvent(SettingsUiEvent.UpdateIncome(income))
                    },
                    label = { Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_monthly_income)) },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_theme_appearance))
            ThemeConfigSelectionGroup(
                currentConfig = settings.themeConfig,
                onConfigSelected = { onEvent(SettingsUiEvent.UpdateTheme(it)) }
            )

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_theme_mode))
            ThemeModeSelectionGroup(
                currentMode = settings.themeMode,
                onModeSelected = { onEvent(SettingsUiEvent.UpdateThemeMode(it)) }
            )

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_receipt_ai_title))
            var isAiExpanded by remember { mutableStateOf(false) }
            AiConfigurationCard(
                expanded = isAiExpanded,
                onExpandToggle = { isAiExpanded = !isAiExpanded },
                onDebugClick = { onEvent(SettingsUiEvent.NavigateTo(SeaweedDestination.AiDebugTelemetry)) },
                title = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_receipt_ai_title),
                description = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_receipt_ai_desc)
            )

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_data_backup_section))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_export_json),
                        icon = Icons.Default.FileDownload,
                        onClick = { exportJsonLauncher.launch("seaweed-ledger-backup.json") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_import_json),
                        icon = Icons.Default.FileUpload,
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_export_csv),
                        icon = Icons.Default.TableView,
                        onClick = { exportCsvLauncher.launch("seaweed-transactions.csv") }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_delete_local_data),
                        icon = Icons.Default.DeleteForever,
                        iconTint = MaterialTheme.colorScheme.error,
                        labelColor = MaterialTheme.colorScheme.error,
                        onClick = { showClearDialog = true }
                    )
                }
            }

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_privacy_policy))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_privacy_policy),
                        icon = Icons.Default.PrivacyTip,
                        onClick = {
                            uriHandler.openUri(PRIVACY_POLICY_URL)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsLinkItem(
                        label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_data_deletion),
                        icon = Icons.Default.Delete,
                        onClick = { onEvent(SettingsUiEvent.NavigateTo(SeaweedDestination.DataDeletion)) }
                    )
                }
            }

            SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_about))
            AboutSection(deviceId = uiState.firebaseDeviceId)

            if (BuildConfig.DEBUG) {
                SectionHeader(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_developer_options), color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = { onEvent(SettingsUiEvent.GenerateTestData) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                ) {
                    Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_generate_test_data))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_delete_dialog_title)) },
            text = { Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_delete_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onEvent(SettingsUiEvent.ClearAllData)
                    }
                ) {
                    Text(
                        stringResource(R.string.applications_seaweed_apps_mobile_features_settings_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.applications_seaweed_apps_mobile_features_settings_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun AboutSection(deviceId: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_app_instance_id),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = deviceId,
                    modifier = Modifier.padding(12.dp),
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                )
            }
            Text(
                text = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_deletion_request_instruction),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ThemeConfigSelectionGroup(
    currentConfig: SeaweedThemeConfig,
    onConfigSelected: (SeaweedThemeConfig) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TonalSelectableCard(
            label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_theme_default),
            isSelected = currentConfig == SeaweedThemeConfig.DEFAULT,
            onClick = { onConfigSelected(SeaweedThemeConfig.DEFAULT) },
            modifier = Modifier.weight(1f)
        )
        TonalSelectableCard(
            label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_theme_coral),
            isSelected = currentConfig == SeaweedThemeConfig.CORAL,
            onClick = { onConfigSelected(SeaweedThemeConfig.CORAL) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ThemeModeSelectionGroup(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TonalSelectableCard(
            label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_mode_system),
            isSelected = currentMode == ThemeMode.SYSTEM,
            onClick = { onModeSelected(ThemeMode.SYSTEM) },
            modifier = Modifier.weight(1f)
        )
        TonalSelectableCard(
            label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_mode_light),
            isSelected = currentMode == ThemeMode.LIGHT,
            onClick = { onModeSelected(ThemeMode.LIGHT) },
            modifier = Modifier.weight(1f)
        )
        TonalSelectableCard(
            label = stringResource(R.string.applications_seaweed_apps_mobile_features_settings_mode_dark),
            isSelected = currentMode == ThemeMode.DARK,
            onClick = { onModeSelected(ThemeMode.DARK) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TonalSelectableCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SettingsLinkItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    labelColor: Color = Color.Unspecified
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenSuccessPreview() {
    MaterialTheme {
        SettingsScreen(
            uiState = SettingsUiState.Success(
                settings = UserSettings(
                    monthlyIncome = 5000.0,
                    themeConfig = SeaweedThemeConfig.DEFAULT,
                    themeMode = ThemeMode.SYSTEM
                ),
                firebaseDeviceId = "test-id-123"
            ),
            onEvent = {},
            navTo = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenLoadingPreview() {
    MaterialTheme {
        SettingsScreen(
            uiState = SettingsUiState.Loading,
            onEvent = {},
            navTo = {}
        )
    }
}
