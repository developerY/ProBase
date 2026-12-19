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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.features.memblox.MemBloxEvent
import com.zoewave.probase.gotmind.features.settings.R
import com.zoewave.probase.gotmind.model.GameSettings
import com.zoewave.probase.gotmind.model.GotMindRoute
import com.zoewave.probase.gotmind.model.InstrumentType
import com.zoewave.probase.gotmind.model.MemBloxEngineType
import com.zoewave.probase.gotmind.model.MindWaveMode
import com.zoewave.probase.gotmind.model.NodeShape
import java.util.Locale

@Composable
fun GamesSettingsScreen(
    gameSettings: GameSettings,
    modifier: Modifier = Modifier,
    onEvent: (SettingsScreenEvent) -> Unit,
    navTo: (GotMindRoute) -> Unit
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
                text = "Games Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // --- System Controls ---
        SettingsSectionTitle("System & Feedback")
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SettingsSwitchField(
                    title = stringResource(R.string.applications_gotmind_features_settings_haptic_title),
                    subtitle = stringResource(R.string.applications_gotmind_features_settings_haptic_subtitle),
                    checked = gameSettings.hapticsEnabled,
                    onCheckedChange = { onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.SetHapticsEnabled(it))) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                SettingsSwitchField(
                    title = stringResource(R.string.applications_gotmind_features_settings_sound_title),
                    subtitle = stringResource(R.string.applications_gotmind_features_settings_sound_subtitle),
                    checked = gameSettings.soundEnabled,
                    onCheckedChange = { onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.SetSoundEnabled(it))) }
                )
            }
        }

        // --- MemBlox ---
        SettingsSectionTitle("MemBlox Gravity")
        ExpandableSettingsCard(
            title = stringResource(R.string.applications_gotmind_features_settings_module_memblox),
            icon = Icons.Default.Speed
        ) {
            SettingsSwitchField(
                title = stringResource(com.zoewave.probase.gotmind.features.memblox.R.string.applications_gotmind_features_memblox_engine_mode),
                subtitle = stringResource(com.zoewave.probase.gotmind.features.memblox.R.string.applications_gotmind_features_memblox_engine_mode_desc),
                checked = gameSettings.engineType == MemBloxEngineType.FALLING,
                onCheckedChange = { isFalling: Boolean ->
                    onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.SetEngineType(if (isFalling) MemBloxEngineType.FALLING else MemBloxEngineType.STATIC)))
                }
            )

            SettingsSliderField(
                label = stringResource(com.zoewave.probase.gotmind.features.memblox.R.string.applications_gotmind_features_memblox_speed),
                value = gameSettings.gameSpeed,
                valueRange = 0.5f..2.0f,
                steps = 15,
                onValueChange = { onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.UpdateSpeed(it))) },
                valueLabel = String.format(Locale.getDefault(), "%.1f", gameSettings.gameSpeed) + "x"
            )

            if (gameSettings.engineType == MemBloxEngineType.FALLING) {
                SettingsSliderField(
                    label = stringResource(com.zoewave.probase.gotmind.features.memblox.R.string.applications_gotmind_features_memblox_drop_height, gameSettings.dropHeight),
                    value = gameSettings.dropHeight.toFloat(),
                    valueRange = 1f..10f,
                    steps = 9,
                    onValueChange = { onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.UpdateDropHeight(it.toInt()))) },
                    valueLabel = "${gameSettings.dropHeight}"
                )

                SettingsSliderField(
                    label = stringResource(com.zoewave.probase.gotmind.features.memblox.R.string.applications_gotmind_features_memblox_drop_duration, gameSettings.dropDurationMillis / 1000f),
                    value = gameSettings.dropDurationMillis.toFloat(),
                    valueRange = 1000f..10000f,
                    steps = 18,
                    onValueChange = { onEvent(SettingsScreenEvent.MemBlox(MemBloxEvent.UpdateDropDuration(it.toInt()))) },
                    valueLabel = String.format(Locale.getDefault(), "%.1f", gameSettings.dropDurationMillis / 1000f) + "s"
                )
            }
        }

        // --- SoundMind ---
        SettingsSectionTitle("SoundMind Audio")
        ExpandableSettingsCard(
            title = stringResource(R.string.applications_gotmind_features_settings_module_soundmind),
            icon = Icons.Default.MusicNote
        ) {
            SettingsDropdownField(
                label = stringResource(R.string.applications_gotmind_features_settings_mindwave_version),
                currentValue = gameSettings.mindWaveMode,
                options = MindWaveMode.entries,
                optionLabels = mapOf(
                    MindWaveMode.CLASSIC to stringResource(R.string.applications_gotmind_features_settings_mindwave_classic),
                    MindWaveMode.SYMPHONY to stringResource(R.string.applications_gotmind_features_settings_mindwave_symphony),
                    MindWaveMode.HARMONIC_ARC to stringResource(R.string.applications_gotmind_features_settings_mindwave_arc),
                    MindWaveMode.HARMONIC_RING to stringResource(R.string.applications_gotmind_features_settings_mindwave_ring)
                ),
                disabledOptions = setOf(MindWaveMode.CLASSIC, MindWaveMode.HARMONIC_ARC, MindWaveMode.HARMONIC_RING),
                onSelected = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetMindWaveMode(it))) }
            )

            SettingsDropdownField(
                label = stringResource(R.string.applications_gotmind_features_settings_mw_node_shape),
                currentValue = gameSettings.mindWaveNodeShape,
                options = NodeShape.entries,
                optionLabels = mapOf(
                    NodeShape.CIRCLE to stringResource(R.string.applications_gotmind_features_settings_mw_node_shape_circle),
                    NodeShape.PIANO_KEY to stringResource(R.string.applications_gotmind_features_settings_mw_node_shape_piano)
                ),
                enabled = false,
                onSelected = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetMindWaveNodeShape(it))) }
            )

            SettingsDropdownField(
                label = stringResource(R.string.applications_gotmind_features_settings_mw_instrument),
                currentValue = gameSettings.instrumentType,
                options = InstrumentType.entries,
                optionLabels = mapOf(
                    InstrumentType.CLEAN_SYNTH to stringResource(R.string.applications_gotmind_features_settings_mw_instrument_clean),
                    InstrumentType.RETRO_8BIT to stringResource(R.string.applications_gotmind_features_settings_mw_instrument_retro),
                    InstrumentType.ZEN_TRIANGLE to stringResource(R.string.applications_gotmind_features_settings_mw_instrument_zen)
                ),
                enabled = false,
                onSelected = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetInstrument(it))) }
            )

            SettingsSwitchField(
                title = stringResource(R.string.applications_gotmind_features_settings_mw_song_master),
                subtitle = stringResource(R.string.applications_gotmind_features_settings_mw_song_master_desc),
                checked = gameSettings.songMasterEnabled,
                enabled = false,
                onCheckedChange = { onEvent(SettingsScreenEvent.Settings(SettingsEvent.SetSongMaster(it))) }
            )
        }

        Spacer(modifier = Modifier.padding(bottom = 32.dp))
    }
}
