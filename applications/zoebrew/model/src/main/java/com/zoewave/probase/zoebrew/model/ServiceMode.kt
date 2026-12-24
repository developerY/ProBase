package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

/**
 * Unified service-mode enum across the ZoeBrew app and backend (Specification §2.4).
 */
@Serializable
enum class ServiceMode(
    val displayLabel: String,
    val shortBadgeLabel: String,
    val actionButtonPrefix: String
) {
    WALK_UP_KIOSK(
        displayLabel = "Walk-Up Kiosk",
        shortBadgeLabel = "Walk-Up Kiosk",
        actionButtonPrefix = "Select Walk-Up Kiosk"
    ),
    DRIVE_THROUGH(
        displayLabel = "Drive-Through",
        shortBadgeLabel = "Drive-Through",
        actionButtonPrefix = "Order Drive-Through Here"
    ),
    CAFE_COUNTER_PICKUP(
        displayLabel = "Counter Pickup",
        shortBadgeLabel = "Counter Pickup",
        actionButtonPrefix = "Select Flagship Café"
    ),
    CAFE_DINE_IN(
        displayLabel = "Dine-In",
        shortBadgeLabel = "Dine-In",
        actionButtonPrefix = "Order Dine-In Here"
    ),
    CAFE_TABLE_DELIVERY(
        displayLabel = "Table Delivery",
        shortBadgeLabel = "Table QR",
        actionButtonPrefix = "Order to Table"
    );

    val isCafeFormat: Boolean
        get() = this == CAFE_COUNTER_PICKUP || this == CAFE_DINE_IN || this == CAFE_TABLE_DELIVERY
}

@Serializable
enum class LocationFormatFilter(val label: String) {
    ALL_FORMATS("All Formats"),
    DRIVE_THROUGH("Drive-Through"),
    WALK_UP_KIOSK("Walk-Up Kiosk"),
    FLAGSHIP_CAFE("Flagship Café");

    fun matches(supportedModes: List<ServiceMode>): Boolean = when (this) {
        ALL_FORMATS -> true
        DRIVE_THROUGH -> ServiceMode.DRIVE_THROUGH in supportedModes
        WALK_UP_KIOSK -> ServiceMode.WALK_UP_KIOSK in supportedModes
        FLAGSHIP_CAFE -> supportedModes.any { it.isCafeFormat }
    }
}
