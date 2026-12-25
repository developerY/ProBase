package com.zoewave.probase.zoebrew

// Import from features
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewBottomNavigationBar
import com.zoewave.probase.zoebrew.features.account.AccountScreen
import com.zoewave.probase.zoebrew.features.cart.CartScreen
import com.zoewave.probase.zoebrew.features.home.HomeScreen
import com.zoewave.probase.zoebrew.features.home.HomeViewModel
import com.zoewave.probase.zoebrew.features.locations.LocationsScreen
import com.zoewave.probase.zoebrew.features.locations.LocationsViewModel
import com.zoewave.probase.zoebrew.features.menu.MenuScreen
import com.zoewave.probase.zoebrew.features.onboarding.OnboardingScreen
import com.zoewave.probase.zoebrew.features.onboarding.OnboardingViewModel
import com.zoewave.probase.zoebrew.features.orders.OrdersScreen
import com.zoewave.probase.zoebrew.features.rewards.RewardsScreen
import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute

@Composable
fun ZoeBrewNavHost(hasCompletedOnboarding: Boolean) {
    val appState = remember { ZoeBrewAppState(hasCompletedOnboarding) }
    // Saved state decides when onboarding ends, so it can't be dismissed without being persisted.
    LaunchedEffect(hasCompletedOnboarding) {
        appState.isOnboarding.value = !hasCompletedOnboarding
    }
    val activeStack = appState.getActiveStack()

    val catalogSyncRepo = hiltViewModel<HomeViewModel>().catalogSyncRepository
    val availabilityMode by catalogSyncRepo.availabilityModeFlow.collectAsStateWithLifecycle(com.zoewave.probase.zoebrew.model.AppAvailabilityMode.ONLINE_LIVE)

    Scaffold(
        topBar = {
            com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewOfflineStatusBar(
                availabilityMode = availabilityMode,
                isOnline = availabilityMode != com.zoewave.probase.zoebrew.model.AppAvailabilityMode.OFFLINE_FIRST_BOOT
            )
        },
        bottomBar = {
            if (!appState.isOnboarding.value) {
                ZoeBrewBottomNavigationBar(
                    selectedTab = appState.selectedTab.value,
                    onTabSelected = { appState.selectedTab.value = it }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            if (appState.isOnboarding.value) {
                val vm = hiltViewModel<OnboardingViewModel>()
                val state by vm.uiState.collectAsStateWithLifecycle()
                OnboardingScreen(
                    uiState = state,
                    onNameChange = vm::updateName,
                    onEmailChange = vm::updateEmail,
                    onContinueAsGuest = vm::submitGuest,
                    onConfirmSignIn = vm::submitSignIn,
                    onFindLocationFirst = { /* TODO */ }
                )
            } else {
                NavDisplay(
                    backStack = activeStack,
                    onBack = { appState.onBack() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    ),
                    entryProvider = entryProvider<ZoeBrewRoute> {
                        entry<ZoeBrewRoute.Home> {
                            val vm = hiltViewModel<HomeViewModel>()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            HomeScreen(
                                uiState = state,
                                onLocationSelectorClick = { activeStack.add(ZoeBrewRoute.Locations) },
                                onCartClick = { activeStack.add(ZoeBrewRoute.CartCheckout) },
                                onOrderNowClick = { appState.selectedTab.value = TopLevelTab.MENU },
                                onFullMenuClick = { appState.selectedTab.value = TopLevelTab.MENU },
                                onCategoryClick = { /* TODO */ },
                                onProductClick = { /* TODO */ },
                                onAcademyClick = { /* TODO */ },
                                onPickupClick = { appState.selectedTab.value = TopLevelTab.ORDERS },
                                onPointsClick = { appState.selectedTab.value = TopLevelTab.REWARDS }
                            )
                        }
                        entry<ZoeBrewRoute.Menu> { MenuScreen() }
                        entry<ZoeBrewRoute.Orders> { OrdersScreen() }
                        entry<ZoeBrewRoute.Rewards> { RewardsScreen() }
                        entry<ZoeBrewRoute.Account> { AccountScreen() }
                        entry<ZoeBrewRoute.Locations> {
                            val vm = hiltViewModel<LocationsViewModel>()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            LocationsScreen(
                                uiState = state,
                                onBackClick = { appState.onBack() },
                                onScanTableQrClick = { }
                            )
                        }
                        entry<ZoeBrewRoute.CartCheckout> { CartScreen() }
                        entry<ZoeBrewRoute.CustomizeDrink> { CartScreen() /* Placeholder */ }
                        entry<ZoeBrewRoute.Academy> { AccountScreen() /* Placeholder */ }
                        entry<ZoeBrewRoute.QrScanner> { OrdersScreen() /* Placeholder */ }
                    }
                )
            }
        }
    }
}
