package com.zoewave.probase.zoebrew.features.menu

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository

class MenuViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `search query and dietary filter toggles narrow results`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)

        val prod1 = Product(productId="p1", categoryId=MenuCategoryId.COFFEE, name="Coffee A", shortDescription="Desc", longDescription="", detailCategoryOverline="C", badgeAttribute="", basePriceCents=100, imageUrl="", blurHash="", artworkPaletteKey="", recipeId="rec", baseCalories=1, baseCaffeineMg=1, baseDietaryLabels = listOf(DietaryLabel.DAIRY_FREE))
        val prod2 = Product(productId="p2", categoryId=MenuCategoryId.MATCHA_GREEN_TEA, name="Matcha", shortDescription="Desc2", longDescription="", detailCategoryOverline="M", badgeAttribute="", basePriceCents=100, imageUrl="", blurHash="", artworkPaletteKey="", recipeId="rec", baseCalories=1, baseCaffeineMg=1, baseDietaryLabels = listOf(DietaryLabel.GLUTEN_FREE))

        every { catalog.productsFlow } returns MutableStateFlow(listOf(prod1, prod2))
        every { ordering.selectedLocationFlow } returns MutableStateFlow(null)

        val prefs = mockk<ZoeBrewPreferencesRepository>()
        every { prefs.selectedServiceModeFlow } returns MutableStateFlow(ServiceMode.WALK_UP_KIOSK)
        every { ordering.cartQuoteFlow } returns MutableStateFlow(
            CartQuote("l", "L", ServiceMode.WALK_UP_KIOSK, emptyList(), 0, 0, 0, null, 0, 0)
        )
        val vm = MenuViewModel(catalog, ordering, prefs)
        
        vm.uiState.test {
            var initialState = awaitItem()
            if (initialState.products.isEmpty()) initialState = awaitItem()
            assertEquals(2, initialState.products.size)
            assertEquals(2, initialState.categories.size)

            vm.onEvent(MenuEvent.SearchChanged("Matcha"))
            val searchedState = awaitItem()
            assertEquals(1, searchedState.products.size)
            assertEquals("p2", searchedState.products[0].productId)

            vm.onEvent(MenuEvent.SearchChanged(""))
            val resetState = awaitItem()
            assertEquals(2, resetState.products.size)

            vm.onEvent(MenuEvent.ToggleDietaryFilter(DietaryLabel.DAIRY_FREE))
            val filteredState = awaitItem()
            assertEquals(1, filteredState.products.size)
            assertEquals("p1", filteredState.products[0].productId)

            vm.onEvent(MenuEvent.ToggleDietaryFilter(DietaryLabel.DAIRY_FREE))
            awaitItem()
            vm.onEvent(MenuEvent.SelectCategory(MenuCategoryId.MATCHA_GREEN_TEA))
            val categoryState = awaitItem()
            assertEquals(listOf("p2"), categoryState.products.map { it.productId })
            assertEquals("chips stay visible while one is selected", 2, categoryState.categories.size)
            
            cancelAndIgnoreRemainingEvents()
        }
    }
}
