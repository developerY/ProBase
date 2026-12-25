package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

@Serializable
data class SelectedModifierChoice(
    val groupId: String,
    val groupTitle: String,
    val optionId: String,
    val optionLabel: String,
    val priceDeltaCents: Long = 0L
)

@Serializable
data class CartItem(
    val cartItemId: String,
    val productId: String,
    val productName: String,
    val imageUrl: String,
    val blurHash: String,
    val artworkPaletteKey: String,
    val quantity: Int,
    val selectedOptionsByGroup: Map<String, List<String>>,
    val customizationSummary: String,
    val unitPriceCents: Long,
    val estimatedCalories: Int,
    val estimatedCaffeineMg: Int,
    val allergenSummary: List<AllergenFlag>,
    val recipeReference: String
) {
    val lineTotalCents: Long
        get() = unitPriceCents * quantity
}

@Serializable
data class CartQuote(
    /** Null, like the name and mode, until the customer chooses a store. */
    val locationId: String?,
    val locationName: String?,
    val serviceMode: ServiceMode?,
    val items: List<CartItem>,
    val subtotalCents: Long,
    val rewardDiscountCents: Long,
    val redeemedPoints: Int,
    val appliedRewardTitle: String?,
    val estimatedTaxCents: Long,
    val totalCents: Long,
    val unavailableItemReasons: Map<String, String> = emptyMap(),
    /** Old unit price by cart item, for items whose menu price changed since they were added. */
    val previousUnitPrices: Map<String, Long> = emptyMap()
) {
    val totalItemCount: Int
        get() = items.sumOf { it.quantity }

    val canCheckout: Boolean
        get() = items.isNotEmpty() && locationId != null &&
            unavailableItemReasons.isEmpty() && previousUnitPrices.isEmpty()
}

/**
 * Canonical order lifecycle states (Specification §13.1).
 */
@Serializable
enum class OrderStatus(
    val badgeLabel: String,
    val headlineLabel: String,
    val isActive: Boolean,
    val isCanceledOrRefunded: Boolean = false
) {
    DRAFT("Draft", "Building Order", false),
    VALIDATING("Validating", "Validating Availability", true),
    AWAITING_PAYMENT("Payment", "Authorizing Payment", true),
    PAYMENT_AUTHORIZED("Authorized", "Payment Authorized", true),
    CONFIRMED("Confirmed", "Order Confirmed", true),
    QUEUED("Queued", "Queued for Crafting", true),
    IN_PREPARATION("Brewing", "In Preparation", true),
    QUALITY_CHECK("Quality Check", "Quality & Packing Check", true),
    READY_FOR_PICKUP("Ready", "Ready for Pickup", true),
    READY_FOR_ARRIVAL("Confirmed", "Ready for Arrival", true),
    ARRIVAL_CONFIRMED("Arrived", "Arrival Confirmed", true),
    AT_PICKUP_POINT("At Pickup", "Collect at Pickup Point", true),
    COMPLETED("Completed", "Enjoy Your ZoeBrew", false),
    CANCEL_REQUESTED("Canceling", "Cancellation Requested", true),
    CANCELED("Canceled", "Order Canceled", false, true),
    PAYMENT_FAILED("Failed", "Payment Declined", false, true),
    REFUND_PENDING("Refunding", "Refund Processing", false, true),
    REFUNDED("Refunded", "Order Refunded", false, true),
    EXCEPTION("Support", "Assistance Requested", true)
}

@Serializable
data class OrderTimelineStep(
    val label: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)

@Serializable
data class Order(
    val orderId: String,
    val displayOrderNumber: String,
    val pickupCode: String,
    val rotatingQrToken: String,
    val idempotencyKey: String,
    val locationId: String,
    val locationName: String,
    val locationAddress: String,
    val serviceMode: ServiceMode,
    val tableToken: String? = null,
    val items: List<CartItem>,
    val subtotalCents: Long,
    val discountCents: Long,
    val taxCents: Long,
    val totalPaidCents: Long,
    val pointsEarned: Int,
    val pointsRedeemed: Int,
    val paymentMethodLabel: String,
    val paymentReference: String,
    val orderStatus: OrderStatus,
    val pickupPointLabel: String,
    val pickupInstructions: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
) {
    val totalItemCount: Int
        get() = items.sumOf { it.quantity }
}

@Serializable
data class PaymentMethodOption(
    val tokenId: String,
    val displayName: String,
    val subtitle: String,
    val isGooglePay: Boolean = true
)

@Serializable
data class ReorderValidationResult(
    val addedItemsCount: Int,
    val unavailableProductNames: List<String>,
    val message: String
)
