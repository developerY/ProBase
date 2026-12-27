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
fun LearnSettingsScreen(
    modifier: Modifier = Modifier,
    interests: List<String> = emptyList(),
    selectedInterests: Set<String> = emptySet(),
    onToggleInterest: (String) -> Unit = {},
    audioNarrationEnabled: Boolean = false,
    onToggleAudioNarration: (Boolean) -> Unit = {},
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
                text = "Learn Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // --- Reading Preferences ---
        SettingsSectionTitle("Reading Preferences")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsSwitchField(
                    title = "Audio Narration",
                    subtitle = "Show a read-aloud button on lessons",
                    checked = audioNarrationEnabled,
                    onCheckedChange = onToggleAudioNarration
                )
            }
        }

        // --- Topic Interests ---
        SettingsSectionTitle("Topic Interests")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                interests.forEachIndexed { index, interest ->
                    if (index > 0) HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                    SettingsSwitchField(
                        title = interest,
                        subtitle = "Include $interest in your interests",
                        checked = interest in selectedInterests,
                        onCheckedChange = { onToggleInterest(interest) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.padding(bottom = 32.dp))
    }
}
