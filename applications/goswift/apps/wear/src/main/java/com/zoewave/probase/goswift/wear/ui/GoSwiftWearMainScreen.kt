package com.zoewave.probase.goswift.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.SwipeDismissableSceneStrategy
import com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination
import com.zoewave.probase.goswift.wear.ui.navigation.goSwiftWearNavEntryProvider
import com.zoewave.probase.goswift.wear.ui.theme.GoSwiftWearTheme

private fun wearDestToKey(dest: GoSwiftDestination): String = when (dest) {
    GoSwiftDestination.Log -> "Log"
    else -> "Home"
}

private fun keyToWearDest(key: String): GoSwiftDestination = when (key) {
    "Log" -> GoSwiftDestination.Log
    else -> GoSwiftDestination.Home
}

@Composable
fun GoSwiftWearMainScreen() {
    val backStack: SnapshotStateList<GoSwiftDestination> = rememberSaveable(
        saver = listSaver(
            save = { list -> list.map(::wearDestToKey) },
            restore = { saved ->
                if (saved.isEmpty()) mutableStateListOf(GoSwiftDestination.Home)
                else saved.map(::keyToWearDest).toMutableStateList()
            }
        )
    ) {
        mutableStateListOf(GoSwiftDestination.Home)
    }

    fun navigateTo(destination: GoSwiftDestination) {
        if (backStack.lastOrNull() == destination) return
        if (destination == GoSwiftDestination.Home) {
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

    GoSwiftWearTheme {
        AppScaffold {
            NavDisplay(
                backStack = backStack,
                sceneStrategies = listOf(SwipeDismissableSceneStrategy()),
                onBack = { navigateBack() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                entryProvider = { dest: GoSwiftDestination ->
                    goSwiftWearNavEntryProvider(
                        key = dest,
                        navigateTo = ::navigateTo,
                        onBack = ::navigateBack
                    )
                }
            )
        }
    }
}
