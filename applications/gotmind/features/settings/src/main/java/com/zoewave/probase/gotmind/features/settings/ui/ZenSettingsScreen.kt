package com.zoewave.probase.gotmind.features.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.model.GotMindRoute

@Composable
fun ZenSettingsScreen(
    modifier: Modifier = Modifier,
    zenSettings: ZenSettings = ZenSettings(),
    onEvent: (SettingsScreenEvent) -> Unit = {},
    navTo: (GotMindRoute) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // --- Top Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navTo(GotMindRoute.Back) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Zen & Mindfulness Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // --- Meditation Controls ---
        SettingsSectionTitle("Meditation & Quiet Time")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsSwitchField(
                    title = "Starting Bell Chime",
                    subtitle = "Play a soft singing-bowl chime when Quiet Time begins",
                    checked = zenSettings.startingBell,
                    onCheckedChange = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetZenStartingBell(it))) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsSwitchField(
                    title = "Ending Bell Chime",
                    subtitle = "Play a soft chime when Quiet Time finishes",
                    checked = zenSettings.endingBell,
                    onCheckedChange = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetZenEndingBell(it))) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsSwitchField(
                    title = "Screen Dimming",
                    subtitle = "Reduce screen brightness during Quiet Time",
                    checked = zenSettings.screenDimming,
                    onCheckedChange = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetZenScreenDimming(it))) }
                )
            }
        }

        // --- Practice Goals ---
        SettingsSectionTitle("Zen Goals & Practice")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsDropdownField(
                    label = "Weekly Mindful Goal",
                    currentValue = zenSettings.weeklyGoal,
                    options = listOf(3, 5, 7),
                    optionLabels = mapOf(
                        3 to "3 Sessions / week",
                        5 to "5 Sessions / week",
                        7 to "7 Sessions / week (Daily)"
                    ),
                    onSelected = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetZenWeeklyGoal(it))) }
                )
            }
        }

        Spacer(modifier = Modifier.padding(bottom = 32.dp))
    }
}
