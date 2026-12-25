package com.zoewave.probase.zoebrew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zoewave.probase.zoebrew.features.account.*
import com.zoewave.probase.zoebrew.features.cart.CartCheckoutViewModel
import com.zoewave.probase.zoebrew.features.cart.CartScreen
import com.zoewave.probase.zoebrew.features.home.HomeScreen
import com.zoewave.probase.zoebrew.features.home.HomeViewModel
import com.zoewave.probase.zoebrew.features.locations.LocationsScreen
import com.zoewave.probase.zoebrew.features.locations.LocationsViewModel
import com.zoewave.probase.zoebrew.features.menu.CustomizeDrinkScreen
import com.zoewave.probase.zoebrew.features.menu.CustomizeDrinkViewModel
import com.zoewave.probase.zoebrew.features.menu.MenuScreen
import com.zoewave.probase.zoebrew.features.menu.MenuViewModel
import com.zoewave.probase.zoebrew.features.orders.OrderDetailScreen
import com.zoewave.probase.zoebrew.features.orders.OrderDetailViewModel
import com.zoewave.probase.zoebrew.features.orders.OrdersScreen
import com.zoewave.probase.zoebrew.features.orders.OrdersViewModel
import com.zoewave.probase.zoebrew.features.orders.QrScannerScreen
import com.zoewave.probase.zoebrew.features.orders.QrScannerViewModel
import com.zoewave.probase.zoebrew.features.rewards.RewardsScreen
import com.zoewave.probase.zoebrew.features.rewards.RewardsViewModel
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute

/**
 * Connects each route to its ViewModel and screen. Route arguments a screen shows are copied into its UI state,
 * so every screen takes only state, events and navigation.
 */
@Composable
internal fun ZoeBrewRouteContent(route: ZoeBrewRoute, appState: ZoeBrewAppState) {
    when (route) {
        // Handled by ZoeBrewNavHost or ZoeBrewAppState.navTo, so never in a back stack.
        ZoeBrewRoute.Onboarding, ZoeBrewRoute.Back, ZoeBrewRoute.SignIn -> Unit
        ZoeBrewRoute.Home -> HomeRoute(appState)
        ZoeBrewRoute.Locations -> LocationsRoute(appState)
        is ZoeBrewRoute.Menu -> MenuRoute(route, appState)
        is ZoeBrewRoute.CustomizeDrink -> CustomizeRoute(route, appState)
        ZoeBrewRoute.CartCheckout -> CartRoute(appState)
        ZoeBrewRoute.Orders -> OrdersRoute(appState)
        is ZoeBrewRoute.OrderDetail -> OrderDetailRoute(route, appState)
        is ZoeBrewRoute.QrScanner -> QrScannerRoute(route, appState)
        ZoeBrewRoute.Rewards -> RewardsRoute(appState)
        ZoeBrewRoute.Account -> AccountRoute(appState)
        is ZoeBrewRoute.Academy -> AcademyRoute(route, appState)
        is ZoeBrewRoute.Support -> SupportRoute(route, appState)
        ZoeBrewRoute.Legal -> LegalScreen(uiState = LegalUiState(), navTo = appState::navTo)
    }
}

@Composable
private fun HomeRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<HomeViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun LocationsRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<LocationsViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedLocationName) {
        if (state.savedLocationName != null) appState.navTo(ZoeBrewRoute.Back)
    }
    LocationsScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun MenuRoute(route: ZoeBrewRoute.Menu, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<MenuViewModel>()
    LaunchedEffect(vm) { vm.initialize(route.initialCategory) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    MenuScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun CustomizeRoute(route: ZoeBrewRoute.CustomizeDrink, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<CustomizeDrinkViewModel>()
    LaunchedEffect(vm) { vm.initialize(route.productId, route.editingCartItemId, route.useFavorite) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isAdded) {
        if (!state.isAdded) return@LaunchedEffect
        appState.navTo(ZoeBrewRoute.Back)
        // Menu shows the cart total itself; from anywhere else, go to the cart so the result is visible.
        if (appState.getActiveStack().last() !is ZoeBrewRoute.Menu) appState.navTo(ZoeBrewRoute.CartCheckout)
    }
    CustomizeDrinkScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun CartRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<CartCheckoutViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.confirmedOrderId) { state.confirmedOrderId?.let(appState::openPlacedOrder) }
    CartScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun OrdersRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<OrdersViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    OrdersScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun OrderDetailRoute(route: ZoeBrewRoute.OrderDetail, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<OrderDetailViewModel>()
    LaunchedEffect(vm) { vm.initialize(route.orderId) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    OrderDetailScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun QrScannerRoute(route: ZoeBrewRoute.QrScanner, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<QrScannerViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) {
        if (!state.isDone) return@LaunchedEffect
        appState.navTo(ZoeBrewRoute.Back)
        // A table code already picks the store, so skip back past the store list too.
        if (appState.getActiveStack().last() == ZoeBrewRoute.Locations) appState.navTo(ZoeBrewRoute.Back)
    }
    QrScannerScreen(uiState = state.copy(purpose = route.purpose, targetOrderId = route.targetOrderId), onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun RewardsRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<RewardsViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    RewardsScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun AccountRoute(appState: ZoeBrewAppState) {
    val vm = hiltViewModel<AccountViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    AccountScreen(uiState = state, onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun AcademyRoute(route: ZoeBrewRoute.Academy, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<AcademyViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    AcademyScreen(uiState = state.copy(selectedLessonId = route.initialLessonId), onEvent = vm::onEvent, navTo = appState::navTo)
}

@Composable
private fun SupportRoute(route: ZoeBrewRoute.Support, appState: ZoeBrewAppState) {
    val vm = hiltViewModel<SupportViewModel>()
    val state by vm.uiState.collectAsStateWithLifecycle()
    SupportScreen(uiState = state.copy(orderNumber = route.orderNumber), onEvent = vm::onEvent, navTo = appState::navTo)
}
