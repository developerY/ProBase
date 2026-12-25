package com.zoewave.probase.zoebrew.features.menu

import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.FavoriteDrinkPreset
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.ModifierGroupStyle
import com.zoewave.probase.zoebrew.model.ModifierOption
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CustomizeDrinkViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val size = ModifierGroup(
        "size", "Size", isRequired = true, minSelections = 1, maxSelections = 1, style = ModifierGroupStyle.CARD_GRID,
        options = listOf(ModifierOption("small", "Small"), ModifierOption("large", "Large", priceDeltaCents = 75, isDefault = true))
    )
    private val toppings = ModifierGroup(
        "toppings", "Toppings", isRequired = false, minSelections = 0, maxSelections = 2, style = ModifierGroupStyle.ADDON_LIST,
        options = listOf("a", "b", "c").map { ModifierOption(it, it) }
    )
    private val product = Product(
        productId = "p1", categoryId = MenuCategoryId.COFFEE, name = "Coffee", shortDescription = "", longDescription = "",
        detailCategoryOverline = "", badgeAttribute = "", basePriceCents = 500, imageUrl = "", blurHash = "",
        artworkPaletteKey = "", recipeId = "r", baseCalories = 1, baseCaffeineMg = 1, modifierGroups = listOf(size, toppings)
    )
    private val products = MutableStateFlow(listOf(product))
    private val favorites = MutableStateFlow(emptyList<FavoriteDrinkPreset>())
    private val cartItems = MutableStateFlow(emptyList<CartItem>())
    private val catalog = mockk<ZoeBrewCatalogSyncRepository> { every { productsFlow } returns products }
    private val ordering = mockk<ZoeBrewOrderingRepository>(relaxed = true) {
        every { favoritesFlow } returns favorites
        every { cartItemsFlow } returns cartItems
    }
    private val cartItem = CartItem(
        "c1", "p1", "Coffee", "", "", "", quantity = 3, selectedOptionsByGroup = mapOf("size" to listOf("small"), "toppings" to listOf("b")),
        customizationSummary = "", unitPriceCents = 500, estimatedCalories = 1, estimatedCaffeineMg = 1, allergenSummary = emptyList(), recipeReference = ""
    )

    private fun viewModel(editing: String? = null, useFavorite: Boolean = false) =
        CustomizeDrinkViewModel(catalog, ordering).apply { initialize("p1", editing, useFavorite) }

    private val CustomizeDrinkViewModel.selections get() = uiState.value.evaluated!!.selectedOptionsByGroup

    @Test
    fun `starts from the product defaults and can be added straight away`() {
        val vm = viewModel()
        assertEquals(listOf("large"), vm.selections["size"])
        assertEquals(575L, vm.uiState.value.totalCents)
        assertTrue(vm.uiState.value.canSubmit)
    }

    @Test
    fun `required choice can be swapped but not emptied`() {
        val vm = viewModel()
        vm.onEvent(CustomizeEvent.ToggleOption(size, "large"))
        assertEquals(listOf("large"), vm.selections["size"])
        vm.onEvent(CustomizeEvent.ToggleOption(size, "small"))
        assertEquals(listOf("small"), vm.selections["size"])
    }

    @Test
    fun `extra topping over the limit is ignored`() {
        val vm = viewModel()
        listOf("a", "b", "c").forEach { vm.onEvent(CustomizeEvent.ToggleOption(toppings, it)) }
        assertEquals(listOf("a", "b"), vm.selections["toppings"])
        vm.onEvent(CustomizeEvent.ToggleOption(toppings, "a"))
        assertEquals(listOf("b"), vm.selections["toppings"])
    }

    @Test
    fun `quantity multiplies the total and stops at one`() {
        val vm = viewModel()
        vm.onEvent(CustomizeEvent.ChangeQuantity(1))
        assertEquals(1150L, vm.uiState.value.totalCents)
        repeat(3) { vm.onEvent(CustomizeEvent.ChangeQuantity(-1)) }
        assertEquals(1, vm.uiState.value.quantity)
    }

    @Test
    fun `editing loads the cart item and saves over it`() {
        cartItems.value = listOf(cartItem)
        coEvery { ordering.addOrUpdateCustomizedProduct(any(), any(), any(), any()) } returns Result.success(cartItem)
        val vm = viewModel(editing = "c1")
        assertTrue(vm.uiState.value.isEditing)
        assertEquals(3, vm.uiState.value.quantity)
        assertEquals(listOf("b"), vm.selections["toppings"])

        vm.onEvent(CustomizeEvent.Submit)

        assertTrue(vm.uiState.value.isAdded)
        coVerify(exactly = 1) { ordering.addOrUpdateCustomizedProduct(product, cartItem.selectedOptionsByGroup, 3, "c1") }
    }

    @Test
    fun `favorite opens with its saved choices`() {
        favorites.value = listOf(FavoriteDrinkPreset("f", "p1", "Coffee", "", mapOf("size" to listOf("small")), 500))
        val vm = viewModel(useFavorite = true)
        assertTrue(vm.uiState.value.isFavorite)
        assertEquals(listOf("small"), vm.selections["size"])
    }

    @Test
    fun `sold out and preview items cannot be added`() {
        val vm = viewModel()
        products.value = listOf(product.copy(isSoldOut = true))
        assertFalse(vm.uiState.value.canSubmit)
        products.value = listOf(product.copy(isPlaceholder = true))
        assertFalse(vm.uiState.value.canSubmit)
        vm.onEvent(CustomizeEvent.Submit)
        coVerify(exactly = 0) { ordering.addOrUpdateCustomizedProduct(any(), any(), any(), any()) }
    }
}
