package com.zoewave.probase.zoebrew

import com.zoewave.probase.zoebrew.features.locations.LocationsEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewBottomNavigationBar
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewOfflineStatusBar
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.features.locations.LocationsScreen
import com.zoewave.probase.zoebrew.features.locations.LocationsViewModel
import com.zoewave.probase.zoebrew.features.onboarding.OnboardingScreen
import com.zoewave.probase.zoebrew.features.onboarding.OnboardingViewModel
import com.zoewave.probase.zoebrew.features.onboarding.SignInSheet
import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute

@Composable
fun ZoeBrewNavHost(viewModel: MainViewModel, hasCompletedOnboarding: Boolean) {
    val appState = rememberSaveable(saver = ZoeBrewAppState.Saver) { ZoeBrewAppState(hasCompletedOnboarding) }
    val connection by viewModel.connection.collectAsStateWithLifecycle()

    // Saved state decides when onboarding ends, so it can't be dismissed without being persisted.
    LaunchedEffect(hasCompletedOnboarding) {
        if (!hasCompletedOnboarding) appState.reset()
        appState.isOnboarding.value = !hasCompletedOnboarding
    }

    Scaffold(
        topBar = {
            ZoeBrewOfflineStatusBar(
                availabilityMode = connection.mode,
                isOnline = connection.isOnline,
                onRetrySync = viewModel::retrySync,
                modifier = Modifier.statusBarsPadding()
            )
        },
        bottomBar = {
            if (!appState.isOnboarding.value) {
                ZoeBrewBottomNavigationBar(selectedTab = appState.selectedTab.value, onTabSelected = appState::selectTab)
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        // Consuming the padding stops each screen's own top bar from adding the status bar height again.
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
            if (appState.isOnboarding.value) OnboardingFlow() else MainContent(appState)
        }
    }

    if (appState.isSigningIn.value) {
        val vm = hiltViewModel<OnboardingViewModel>()
        val state by vm.uiState.collectAsStateWithLifecycle()
        SignInSheet(
            uiState = state,
            onEvent = vm::onEvent,
            navTo = { appState.isSigningIn.value = false }
        )
    }
}

@Composable
private fun MainContent(appState: ZoeBrewAppState) {
    // Every tab keeps its entries composed into state holders, so switching tabs preserves each one.
    val entriesByTab = TopLevelTab.entries.associateWith { tab ->
        key(tab) {
            rememberDecoratedNavEntries(
                backStack = appState.stackFor(tab),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                entryProvider = { route: ZoeBrewRoute ->
                    // The same screen can be open in two tabs; each needs its own state.
                    NavEntry(route, contentKey = "${tab.name}:$route") { ZoeBrewRouteContent(it, appState) }
                }
            )
        }
    }
    val tab = appState.selectedTab.value
    val home = entriesByTab.getValue(TopLevelTab.HOME)
    NavDisplay(
        // Home sits underneath the other tabs so Back from their first screen leads there.
        entries = if (tab == TopLevelTab.HOME) home else home.take(1) + entriesByTab.getValue(tab),
        onBack = appState::onBack
    )
}

@Composable
private fun OnboardingFlow() {
    var isChoosingLocation by rememberSaveable { mutableStateOf(false) }
    var chosenLocationName by rememberSaveable { mutableStateOf<String?>(null) }

    if (isChoosingLocation) {
        val vm = hiltViewModel<LocationsViewModel>()
        val state by vm.uiState.collectAsStateWithLifecycle()
        BackHandler { isChoosingLocation = false }
        LaunchedEffect(state.savedLocationName) {
            state.savedLocationName?.let {
                chosenLocationName = it
                isChoosingLocation = false
                vm.onEvent(LocationsEvent.SelectionHandled)
            }
        }
        LocationsScreen(
            uiState = state.copy(canScanTableCode = false), // There is no back stack to scan from yet.
            onEvent = vm::onEvent,
            navTo = { isChoosingLocation = false }
        )
    } else {
        val vm = hiltViewModel<OnboardingViewModel>()
        val state by vm.uiState.collectAsStateWithLifecycle()
        OnboardingScreen(
            uiState = state.copy(chosenLocationName = chosenLocationName),
            onEvent = vm::onEvent,
            navTo = { if (it == ZoeBrewRoute.Locations) isChoosingLocation = true }
        )
    }
}
