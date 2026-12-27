package com.zoewave.probase.ashbike.wear

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zoewave.probase.ashbike.wear.data.health.WearPermissions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.SwipeDismissableSceneStrategy
import com.zoewave.probase.ashbike.wear.ui.navigation.AshBikeRoute
import com.zoewave.probase.ashbike.wear.ui.navigation.ashBikeWearNavEntryProvider

/** @param onReady called once rides can be recorded, so sensors are never started before that. */
@Composable
fun AshBikeWearUI(onReady: () -> Unit) {
    val context = LocalContext.current
    var canRecord by remember { mutableStateOf(WearPermissions.canRecordRides(context)) }
    // Picks up a change made in system settings.
    LifecycleResumeEffect(Unit) {
        canRecord = WearPermissions.canRecordRides(context)
        onPauseOrDispose { }
    }

    if (!canRecord) {
        AppScaffold {
            WearPermissionScreen(onResult = { canRecord = WearPermissions.canRecordRides(context) })
        }
        return
    }
    LaunchedEffect(Unit) { onReady() }

    // 3. The Source of Truth for Nav3
    // We explicitly set the starting destination to your new Pager
    val backStack = remember {
        mutableStateListOf<AshBikeRoute>(AshBikeRoute.Core.HomePager)
    }

    // 4. The Main App Scaffold & Navigation Engine
    AppScaffold {
        NavDisplay(
            entries = backStack.map { key ->
                ashBikeWearNavEntryProvider(
                    key = key,
                    navigateTo = { dest -> backStack.add(dest) }
                )
            },
            sceneStrategies = listOf(SwipeDismissableSceneStrategy()),
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeLast()
                }
            }
        )
    }
}