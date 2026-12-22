package com.zoewave.probase.kocolor.features.store.ui

import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrand

sealed interface StoreEvent {
    data object ToggleExpansion : StoreEvent
    data object EnterStore : StoreEvent
    data class SelectCatalogBrand(val brand: CatalogBrand) : StoreEvent
    data class AddProductToInventory(val itemId: String) : StoreEvent
    data class ToggleFavorite(val itemId: String) : StoreEvent
    data object OpenCart : StoreEvent
    data object CloseCart : StoreEvent
    data class RemoveFromCart(val itemId: String) : StoreEvent
    data object CheckoutCart : StoreEvent
    data object ClearCheckoutSuccess : StoreEvent
}
