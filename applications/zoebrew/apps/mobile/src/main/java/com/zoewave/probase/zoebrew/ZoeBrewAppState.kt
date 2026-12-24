package com.zoewave.probase.zoebrew

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute

class ZoeBrewAppState(hasCompletedOnboarding: Boolean = false) {
    val homeStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Home)
    val menuStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Menu(null))
    val ordersStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Orders)
    val rewardsStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Rewards)
    val accountStack = mutableStateListOf<ZoeBrewRoute>(ZoeBrewRoute.Account)

    val selectedTab = mutableStateOf(TopLevelTab.HOME)
    val isOnboarding = mutableStateOf(!hasCompletedOnboarding)

    fun getActiveStack() = when (selectedTab.value) {
        TopLevelTab.HOME -> homeStack
        TopLevelTab.MENU -> menuStack
        TopLevelTab.ORDERS -> ordersStack
        TopLevelTab.REWARDS -> rewardsStack
        TopLevelTab.ACCOUNT -> accountStack
    }

    fun onBack() {
        val stack = getActiveStack()
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }
}
