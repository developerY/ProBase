package com.zoewave.probase.goswift.mobile.ui.navigation

import androidx.navigation3.runtime.NavEntry
import com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination
import com.zoewave.probase.goswift.mobile.home.ui.HomeUiRoute
import com.zoewave.probase.goswift.mobile.settings.ui.SettingsUiRoute
import com.zoewave.probase.goswift.mobile.shots.ui.ShotsUiRoute
import com.zoewave.probase.goswift.mobile.healthsync.ui.HealthSyncUiRoute
import com.zoewave.probase.goswift.mobile.input.ui.InputUiRoute

@Suppress("UnusedParameter")
fun goSwiftNavEntryProvider(
    key: GoSwiftDestination,
    navigateTo: (GoSwiftDestination) -> Unit,
    onBack: () -> Unit
): NavEntry<GoSwiftDestination> {
    return when (key) {
        GoSwiftDestination.Home -> NavEntry(key) {
            HomeUiRoute(onNavigateToSync = { navigateTo(GoSwiftDestination.HealthSync) })
        }
        GoSwiftDestination.Schedule -> NavEntry(key) {
            ShotsUiRoute()
        }
        GoSwiftDestination.HealthSync -> NavEntry(key) {
            HealthSyncUiRoute(onNavigateBack = onBack)
        }
        GoSwiftDestination.Settings -> NavEntry(key) {
            SettingsUiRoute(onNavigateBack = onBack)
        }
        GoSwiftDestination.Log -> NavEntry(key) {
            InputUiRoute(
                onBack = onBack,
                navTo = navigateTo
            )
        }
    }
}
