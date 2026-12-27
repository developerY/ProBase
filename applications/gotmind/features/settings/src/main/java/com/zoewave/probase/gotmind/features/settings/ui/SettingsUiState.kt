package com.zoewave.probase.gotmind.features.settings.ui

import com.zoewave.probase.gotmind.features.memblox.MemBloxEvent
import com.zoewave.probase.gotmind.model.GameSettings
import com.zoewave.probase.gotmind.model.ThemeSettings

data class SettingsUiState(
    val gameSettings: GameSettings = GameSettings(),
    val themeSettings: ThemeSettings = ThemeSettings(),
    val firebaseId: String = ""
)

data class ZenSettings(
    val startingBell: Boolean = true,
    val endingBell: Boolean = true,
    val screenDimming: Boolean = false,
    val weeklyGoal: Int = 3
)

sealed interface SettingsScreenEvent {
    data class Settings(val event: SettingsEvent) : SettingsScreenEvent
    data class MemBlox(val event: MemBloxEvent) : SettingsScreenEvent
}
