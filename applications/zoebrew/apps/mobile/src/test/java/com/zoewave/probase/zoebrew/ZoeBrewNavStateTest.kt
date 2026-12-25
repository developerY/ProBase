package com.zoewave.probase.zoebrew

import com.zoewave.probase.zoebrew.model.navigation.TopLevelTab
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import org.junit.Assert.assertEquals
import org.junit.Test
import com.zoewave.probase.zoebrew.model.navigation.QrScanPurpose
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertNull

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

    @Test
    fun `navigation survives being saved and restored`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.navTo(ZoeBrewRoute.QrScanner(QrScanPurpose.CAFE_TABLE_TOKEN))
        state.openMenu(MenuCategoryId.BOBA)
        state.navTo(ZoeBrewRoute.CustomizeDrink("p1", editingCartItemId = "c1"))

        val saved = with(ZoeBrewAppState.Saver) { SaverScope { true }.save(state) }!!
        val restored = ZoeBrewAppState.Saver.restore(saved)!!

        assertEquals(false, restored.isOnboarding.value)
        assertEquals(TopLevelTab.MENU, restored.selectedTab.value)
        TopLevelTab.entries.forEach { assertEquals(state.stackFor(it).toList(), restored.stackFor(it).toList()) }
    }

    @Test
    fun `unreadable saved navigation is dropped`() {
        assertNull(ZoeBrewAppState.Saver.restore("not json"))
    }

    @Test
    fun `placed order replaces the cart and Back leads to the orders list then Home`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.openMenu(null)
        state.navTo(ZoeBrewRoute.CartCheckout)

        state.openPlacedOrder("o1")

        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Menu(null)), state.menuStack.toList())
        assertEquals(ZoeBrewRoute.OrderDetail("o1"), state.getActiveStack().last())
        state.onBack()
        assertEquals(ZoeBrewRoute.Orders, state.getActiveStack().last())
        state.onBack()
        assertEquals(TopLevelTab.HOME, state.selectedTab.value)
    }

    @Test
    fun `tapping the current tab returns to its first screen`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.navTo(ZoeBrewRoute.Locations)
        state.selectTab(TopLevelTab.HOME)
        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Home), state.homeStack.toList())
    }

    @Test
    fun `navTo switches tab for tab routes and opens other screens on top`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.navTo(ZoeBrewRoute.Locations)
        assertEquals(ZoeBrewRoute.Locations, state.homeStack.last())
        state.navTo(ZoeBrewRoute.Back)
        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Home), state.homeStack.toList())

        state.navTo(ZoeBrewRoute.Rewards)
        assertEquals(TopLevelTab.REWARDS, state.selectedTab.value)
        assertEquals(1, state.homeStack.size)
    }

    @Test
    fun `sign-in opens over the current screen without entering a back stack`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.navTo(ZoeBrewRoute.Rewards)
        state.navTo(ZoeBrewRoute.SignIn)
        assertEquals(true, state.isSigningIn.value)
        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Rewards), state.rewardsStack.toList())
    }

    @Test
    fun `browsing the menu from the cart leaves no cart behind`() {
        val state = ZoeBrewAppState(hasCompletedOnboarding = true)
        state.navTo(ZoeBrewRoute.CartCheckout)
        state.navTo(ZoeBrewRoute.Menu(MenuCategoryId.BOBA))
        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Home), state.homeStack.toList())
        assertEquals(listOf<ZoeBrewRoute>(ZoeBrewRoute.Menu(MenuCategoryId.BOBA)), state.menuStack.toList())
        assertEquals(TopLevelTab.MENU, state.selectedTab.value)
    }
}
