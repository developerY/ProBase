package com.zoewave.probase.goswift.features.main.graphics

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import com.zoewave.probase.goswift.data.PreferencesRepository
import com.zoewave.probase.goswift.data.caffeine.MeasurementUnitSystem

/** The units chosen in Settings. */
val LocalUnitSystem = staticCompositionLocalOf { MeasurementUnitSystem.METRIC }

private val LocalHapticsEnabled = staticCompositionLocalOf { false }

/** Wrap each app's whole UI in this, so every screen follows the units and haptics settings. */
@Composable
fun ProvideDisplayPreferences(preferences: PreferencesRepository, content: @Composable () -> Unit) {
    val unitSystem by preferences.unitSystem.collectAsState(MeasurementUnitSystem.METRIC)
    val hapticsEnabled by preferences.hapticsEnabled.collectAsState(false)
    CompositionLocalProvider(
        LocalUnitSystem provides unitSystem,
        LocalHapticsEnabled provides hapticsEnabled,
        content = content
    )
}

/** Call the result when something is logged. Does nothing when haptics are off in Settings. */
@Composable
fun rememberLogHaptic(): () -> Unit {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) {
        { if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
    }
}
