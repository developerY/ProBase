package com.zoewave.probase.zoebrew.model.navigation

import com.zoewave.probase.zoebrew.model.MenuCategoryId
import kotlinx.serialization.Serializable

@Serializable
enum class TopLevelTab(val label: String) {
    HOME("Home"),
    MENU("Menu"),
    ORDERS("Orders"),
    REWARDS("Rewards"),
    ACCOUNT("Account")
}

@Serializable
enum class QrScanPurpose {
    DRIVE_THROUGH_ARRIVAL,
    KIOSK_PAIRING,
    CAFE_TABLE_TOKEN
}

@Serializable
sealed interface ZoeBrewRoute {
    @Serializable
    data object Onboarding : ZoeBrewRoute

    @Serializable
    data object Home : ZoeBrewRoute

    /** Request to leave the current screen. Never stored in a back stack. */
    @Serializable
    data object Back : ZoeBrewRoute

    /** Request to open the sign-in sheet over the current screen. Never stored in a back stack. */
    @Serializable
    data object SignIn : ZoeBrewRoute

    @Serializable
    data object Locations : ZoeBrewRoute

    @Serializable
    data class Menu(val initialCategory: MenuCategoryId? = null) : ZoeBrewRoute

    @Serializable
    data class CustomizeDrink(
        val productId: String,
        val editingCartItemId: String? = null,
        val useFavorite: Boolean = false
    ) : ZoeBrewRoute

    @Serializable
    data object CartCheckout : ZoeBrewRoute

    @Serializable
    data object Orders : ZoeBrewRoute

    @Serializable
    data class OrderDetail(val orderId: String) : ZoeBrewRoute

    @Serializable
    data class Support(val orderNumber: String? = null) : ZoeBrewRoute

    @Serializable
    data object Legal : ZoeBrewRoute

    @Serializable
    data object Rewards : ZoeBrewRoute

    @Serializable
    data object Account : ZoeBrewRoute

    @Serializable
    data class Academy(val initialLessonId: String? = null) : ZoeBrewRoute

    @Serializable
    data class QrScanner(
        val purpose: QrScanPurpose,
        val targetOrderId: String? = null
    ) : ZoeBrewRoute
}
