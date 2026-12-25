package com.zoewave.probase.zoebrew.features.menu

import app.cash.turbine.test
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.ModifierGroupStyle
import com.zoewave.probase.zoebrew.model.ModifierOption
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CustomizeDrinkViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `viewModel evaluates correctly`() = runTest {
        val catalog = mockk<ZoeBrewCatalogSyncRepository>(relaxed = true)
        val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true)

        val prod1 = Product(productId="p1", categoryId=MenuCategoryId.COFFEE, name="Coffee A", shortDescription="Desc", longDescription="", detailCategoryOverline="C", badgeAttribute="", basePriceCents=100, imageUrl="", blurHash="", artworkPaletteKey="", recipeId="rec", baseCalories=1, baseCaffeineMg=1, modifierGroups = listOf(
            ModifierGroup("size", "Size", true, 1, 1, ModifierGroupStyle.SEGMENTED_TWO, listOf(
                ModifierOption("small", "Small")
            ))
        ))

        every { catalog.productsFlow } returns MutableStateFlow(listOf(prod1))

        val vm = CustomizeDrinkViewModel(catalog, ordering)
        vm.initialize("p1", null)

        vm.uiState.test {
            var state = awaitItem()
            while (state.product == null) {
                state = awaitItem()
            }
            assertEquals("p1", state.product?.productId)

            // Evaluated may be initially invalid because "size" is required
            assertFalse(state.evaluated!!.isValid)

            vm.updateSelection("size", "small", 1)
            val nextState = awaitItem()
            assertEquals(true, nextState.evaluated!!.isValid)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
