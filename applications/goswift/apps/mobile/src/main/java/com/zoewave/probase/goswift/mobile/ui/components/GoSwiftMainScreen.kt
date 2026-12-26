package com.zoewave.probase.goswift.mobile.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination
import com.zoewave.probase.goswift.mobile.ui.navigation.goSwiftNavEntryProvider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private fun destinationToKey(dest: GoSwiftDestination): String = when (dest) {
    GoSwiftDestination.Home -> "Home"
    GoSwiftDestination.Schedule -> "Schedule"
    GoSwiftDestination.Log -> "Log"
    GoSwiftDestination.HealthSync -> "HealthSync"
    GoSwiftDestination.Settings -> "Settings"
}

private fun keyToDestination(key: String): GoSwiftDestination = when (key) {
    "Schedule" -> GoSwiftDestination.Schedule
    "Log" -> GoSwiftDestination.Log
    "HealthSync" -> GoSwiftDestination.HealthSync
    "Settings" -> GoSwiftDestination.Settings
    else -> GoSwiftDestination.Home
}

@Composable
fun GoSwiftMainScreen(
    initialDestination: GoSwiftDestination = GoSwiftDestination.Home
) {
    val backStack: SnapshotStateList<GoSwiftDestination> = rememberSaveable(
        saver = listSaver(
            save = { list -> list.map(::destinationToKey) },
            restore = { saved ->
                if (saved.isEmpty()) mutableStateListOf(initialDestination)
                else saved.map(::keyToDestination).toMutableStateList()
            }
        )
    ) {
        if (initialDestination == GoSwiftDestination.HealthSync) {
            mutableStateListOf(GoSwiftDestination.Home, GoSwiftDestination.HealthSync)
        } else {
            mutableStateListOf(initialDestination)
        }
    }

    val currentDestination = backStack.lastOrNull() ?: GoSwiftDestination.Home

    val rootDestinations = listOf(
        GoSwiftDestination.Home,
        GoSwiftDestination.Schedule,
        GoSwiftDestination.Log,
        GoSwiftDestination.Settings
    )

    fun navigateTo(destination: GoSwiftDestination) {
        if (backStack.lastOrNull() == destination) return
        if (rootDestinations.contains(destination)) {
            backStack.clear()
            backStack.add(destination)
        } else {
            backStack.add(destination)
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        navigateBack()
    }

    val adaptiveInfo = currentWindowAdaptiveInfo()
    val navSuiteType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)

    NavigationSuiteScaffold(
        layoutType = navSuiteType,
        navigationSuiteItems = {
            item(
                selected = currentDestination == GoSwiftDestination.Home ||
                    currentDestination == GoSwiftDestination.HealthSync,
                onClick = { navigateTo(GoSwiftDestination.Home) },
                icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Live Fuel") },
                label = { NavLabel("Home") }
            )
            item(
                selected = currentDestination == GoSwiftDestination.Schedule,
                onClick = { navigateTo(GoSwiftDestination.Schedule) },
                icon = { Icon(imageVector = Icons.AutoMirrored.Filled.List, contentDescription = "Schedule") },
                label = { NavLabel("Schedule") }
            )
            item(
                selected = currentDestination == GoSwiftDestination.Log,
                onClick = { navigateTo(GoSwiftDestination.Log) },
                icon = { Icon(imageVector = Icons.Default.AddCircleOutline, contentDescription = "Log") },
                label = { NavLabel("Log") }
            )
            item(
                selected = currentDestination == GoSwiftDestination.Settings,
                onClick = { navigateTo(GoSwiftDestination.Settings) },
                icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings") },
                label = { NavLabel("Settings") }
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            NavDisplay(
                backStack = backStack,
                onBack = { navigateBack() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                entryProvider = { key ->
                    goSwiftNavEntryProvider(
                        key = key,
                        navigateTo = { dest -> navigateTo(dest) },
                        onBack = { navigateBack() }
                    )
                }
            )
        }
    }
}

/** Four labels share the width of the phone, so their text stops growing at 150% to stay on one line. */
@Composable
private fun NavLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.5f))
    ) {
        Text(text, maxLines = 1, softWrap = false)
    }
}
