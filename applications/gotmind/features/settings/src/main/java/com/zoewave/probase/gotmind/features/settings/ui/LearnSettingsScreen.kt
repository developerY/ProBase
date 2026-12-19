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
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.model.GotMindRoute

@Composable
fun LearnSettingsScreen(
    modifier: Modifier = Modifier,
    navTo: (GotMindRoute) -> Unit = {}
) {
    var dailyReminder by remember { mutableStateOf(true) }
    var scienceCategory by remember { mutableStateOf(true) }
    var mindCategory by remember { mutableStateOf(true) }
    var historyCategory by remember { mutableStateOf(true) }
    var fontSizePreference by remember { mutableStateOf("Standard") }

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
                text = "Learn Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // --- Discovery Preferences ---
        SettingsSectionTitle("Discovery Preferences")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsSwitchField(
                    title = "Daily Learning Reminder",
                    subtitle = "Receive a gentle notification with the featured discovery",
                    checked = dailyReminder,
                    onCheckedChange = { dailyReminder = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsDropdownField(
                    label = "Reading Font Size",
                    currentValue = fontSizePreference,
                    options = listOf("Standard", "Large", "Extra Large"),
                    optionLabels = mapOf(
                        "Standard" to "Standard (14sp)",
                        "Large" to "Large (16sp)",
                        "Extra Large" to "Extra Large (18sp)"
                    ),
                    onSelected = { fontSizePreference = it }
                )
            }
        }

        // --- Topic Customization ---
        SettingsSectionTitle("Topic Interests")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsSwitchField(
                    title = "Science & Cosmos",
                    subtitle = "Space, physics, and biological discovery",
                    checked = scienceCategory,
                    onCheckedChange = { scienceCategory = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsSwitchField(
                    title = "Mind & Psychology",
                    subtitle = "Cognition, memory, and neurobiology",
                    checked = mindCategory,
                    onCheckedChange = { mindCategory = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsSwitchField(
                    title = "History & Culture",
                    subtitle = "Ideas, philosophy, and global traditions",
                    checked = historyCategory,
                    onCheckedChange = { historyCategory = it }
                )
            }
        }

        Spacer(modifier = Modifier.padding(bottom = 32.dp))
    }
}
