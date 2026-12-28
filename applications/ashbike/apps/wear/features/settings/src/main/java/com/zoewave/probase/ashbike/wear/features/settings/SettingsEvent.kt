package com.zoewave.probase.ashbike.wear.features.settings

sealed interface SettingsEvent {
    data class ToggleAutoPause(val isEnabled: Boolean) : SettingsEvent
    data class ToggleMetricUnits(val isMetric: Boolean) : SettingsEvent
}
