package com.zoewave.probase.ashbike.wear.features.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.zoewave.ashbike.wear.settings.R

@Composable
fun WearSettingsPage(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onNavigateToAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScalingLazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 24.dp, bottom = 32.dp, start = 8.dp, end = 8.dp)
    ) {
        // --- Header ---
        item {
            ListHeader {
                Text(
                    text = stringResource(R.string.applications_ashbike_apps_wear_features_settings_settings_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = uiState.isAutoPauseEnabled,
                onCheckedChange = { onEvent(SettingsEvent.ToggleAutoPause(it)) },
                label = { Text(stringResource(R.string.applications_ashbike_apps_wear_features_settings_auto_pause_label)) },
                secondaryLabel = { Text(stringResource(R.string.applications_ashbike_apps_wear_features_settings_auto_pause_description), color = Color.Gray) },
                toggleControl = { Switch(checked = uiState.isAutoPauseEnabled, onCheckedChange = null) },
                appIcon = { Icon(imageVector = Icons.Default.Timer, contentDescription = null) }
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = uiState.isMetricUnits,
                onCheckedChange = { onEvent(SettingsEvent.ToggleMetricUnits(it)) },
                label = { Text(stringResource(R.string.applications_ashbike_apps_wear_features_settings_use_metric_label)) },
                secondaryLabel = { Text(
                    stringResource(
                        if (uiState.isMetricUnits) R.string.applications_ashbike_apps_wear_features_settings_metric_units_description
                        else R.string.applications_ashbike_apps_wear_features_settings_imperial_units_description
                    ), color = Color.Gray) },
                toggleControl = { Switch(checked = uiState.isMetricUnits, onCheckedChange = null) },
                appIcon = { Icon(imageVector = Icons.Default.Speed, contentDescription = null) }
            )
        }
        item {
            Chip(
                label = { Text(stringResource(R.string.applications_ashbike_apps_wear_features_settings_about_label)) },
                onClick = onNavigateToAbout, // Wired up the navigation!
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.applications_ashbike_apps_wear_features_settings_about_icon_cd)
                    )
                },
                colors = ChipDefaults.secondaryChipColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(
    device = WearDevices.SMALL_ROUND,
    showSystemUi = true,
    backgroundColor = 0xFF000000,
    showBackground = true,
    name = "Small Watch"
)
@Preview(
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
    backgroundColor = 0xFF000000,
    showBackground = true,
    name = "Large Watch"
)
@Composable
fun WearSettingsPagePreview() {
    MaterialTheme {
        WearSettingsPage(
            uiState = SettingsUiState(), // Pass the default dummy state
            onEvent = {},
            onNavigateToAbout = {},
        )
    }
}