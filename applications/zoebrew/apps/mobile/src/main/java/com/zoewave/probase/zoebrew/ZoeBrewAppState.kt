package com.zoewave.probase.zoebrew

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class ZoeBrewAppState(hasCompletedOnboarding: Boolean = false) {
    val homeStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Home)
    val menuStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Menu(null))
    val ordersStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Orders)
    val rewardsStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Rewards)
    val accountStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Account)

    val selectedTab = mutableStateOf(TopLevelTab.HOME)
    val isOnboarding = mutableStateOf(!hasCompletedOnboarding)
    val isSigningIn = mutableStateOf(false)

    fun stackFor(tab: TopLevelTab): SnapshotStateList<ZoeBrewRoute> = when (tab) {
        TopLevelTab.HOME -> homeStack
        TopLevelTab.MENU -> menuStack
        TopLevelTab.ORDERS -> ordersStack
        TopLevelTab.REWARDS -> rewardsStack
        TopLevelTab.ACCOUNT -> accountStack
    }

    fun getActiveStack() = stackFor(selectedTab.value)

    /** The one place screens navigate through: decides whether a route goes back, switches tab or opens on top. */
    fun navTo(route: ZoeBrewRoute) {
        when (route) {
            ZoeBrewRoute.Back -> onBack()
            ZoeBrewRoute.SignIn -> isSigningIn.value = true
            ZoeBrewRoute.Home -> selectTab(TopLevelTab.HOME)
            ZoeBrewRoute.Orders -> selectTab(TopLevelTab.ORDERS)
            ZoeBrewRoute.Rewards -> selectTab(TopLevelTab.REWARDS)
            ZoeBrewRoute.Account -> selectTab(TopLevelTab.ACCOUNT)
            is ZoeBrewRoute.Menu -> {
                // Browsing from an empty cart replaces it, so it isn't waiting on the other tab later.
                if (getActiveStack().last() == ZoeBrewRoute.CartCheckout) onBack()
                openMenu(route.initialCategory)
            }
            ZoeBrewRoute.Onboarding -> Unit // Shown from saved state, never navigated to.
            else -> push(route)
        }
    }

    private fun push(route: ZoeBrewRoute) {
        val stack = getActiveStack()
        if (stack.last() != route) stack.add(route)
    }

    /** Pops the current screen; from the root of another tab, returns to Home. */
    fun onBack() {
        val stack = getActiveStack()
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else {
            selectedTab.value = TopLevelTab.HOME
        }
    }

    /** Switches tab; tapping the current tab returns to its first screen. */
    fun selectTab(tab: TopLevelTab) {
        if (tab == selectedTab.value) popToRoot(tab) else selectedTab.value = tab
    }

    fun openMenu(category: MenuCategoryId?) {
        menuStack.clear()
        menuStack.add(ZoeBrewRoute.Menu(category))
        selectedTab.value = TopLevelTab.MENU
    }

    /** Leaves the cart behind so Back from the new order doesn't return to an empty cart. */
    fun openPlacedOrder(orderId: String) {
        getActiveStack().removeAll { it is ZoeBrewRoute.CartCheckout }
        popToRoot(TopLevelTab.ORDERS)
        ordersStack.add(ZoeBrewRoute.OrderDetail(orderId))
        selectedTab.value = TopLevelTab.ORDERS
    }

    /** Clears every stack, so the next customer doesn't land on the previous one's screens. */
    fun reset() {
        TopLevelTab.entries.forEach(::popToRoot)
        selectedTab.value = TopLevelTab.HOME
    }

    private fun popToRoot(tab: TopLevelTab) {
        val stack = stackFor(tab)
        if (stack.size > 1) stack.removeRange(1, stack.size)
    }

    @Serializable
    private data class Saved(
        val onboarding: Boolean,
        val signingIn: Boolean,
        val tab: TopLevelTab,
        val stacks: Map<TopLevelTab, List<ZoeBrewRoute>>
    )

    companion object {
        val Saver: Saver<ZoeBrewAppState, String> = Saver(
            save = { state ->
                Json.encodeToString(
                    Saved.serializer(),
                    Saved(
                        onboarding = state.isOnboarding.value,
                        signingIn = state.isSigningIn.value,
                        tab = state.selectedTab.value,
                        stacks = TopLevelTab.entries.associateWith { state.stackFor(it).toList() }
                    )
                )
            },
            restore = { raw ->
                // An app update can change the routes; starting fresh beats crashing on old ones.
                runCatching { Json.decodeFromString(Saved.serializer(), raw) }.getOrNull()?.let { saved ->
                    ZoeBrewAppState(hasCompletedOnboarding = !saved.onboarding).apply {
                        selectedTab.value = saved.tab
                        isSigningIn.value = saved.signingIn
                        saved.stacks.forEach { (tab, routes) ->
                            if (routes.isNotEmpty()) stackFor(tab).apply { clear(); addAll(routes) }
                        }
                    }
                }
            }
        )
    }
}
