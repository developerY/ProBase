package com.zoewave.probase.zoebrew

import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoeBrewNavStateTest {
    @Test
    fun `Start route is Onboarding when hasCompletedOnboarding is false`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = false)
        assertEquals(true, state.isOnboarding.value)
    }

    @Test
    fun `Start route is Home when hasCompletedOnboarding is true`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        assertEquals(false, state.isOnboarding.value)
        assertEquals(TopLevelTab.HOME, state.selectedTab.value)
    }

    @Test
    fun `Switching tabs preserves independent back stack`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.homeStack.add(ZoeBrewRoute.Locations)
        
        state.selectedTab.value = TopLevelTab.MENU
        state.menuStack.add(ZoeBrewRoute.CustomizeDrink("prod1"))

        state.selectedTab.value = TopLevelTab.HOME
        assertEquals(ZoeBrewRoute.Locations, state.homeStack.last())

        state.selectedTab.value = TopLevelTab.MENU
        assertEquals(ZoeBrewRoute.CustomizeDrink("prod1"), state.menuStack.last())
    }

    @Test
    fun `Pushing CustomizeDrink then onBack returns to previous route without clearing other tabs`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.selectedTab.value = TopLevelTab.MENU
        
        state.menuStack.add(ZoeBrewRoute.CustomizeDrink("prod1"))
        state.onBack()

        assertEquals(ZoeBrewRoute.Menu(null), state.menuStack.last())
    }
}
