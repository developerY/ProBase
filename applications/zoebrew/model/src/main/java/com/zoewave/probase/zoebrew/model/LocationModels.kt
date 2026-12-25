package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

@Serializable
data class Coordinates(
    val latitude: Double,
    val longitude: Double
)

@Serializable
enum class EquipmentCapability {
    ESPRESSO_BAR,
    MATCHA_WHISK,
    BOBA_COOKER,
    BLENDED_SMOOTHIE,
    KOMBUCHA_TAP,
    BOTANICAL_INFUSION,
    SPARKLING_CARBONATOR,
    ZERO_PROOF_MIXOLOGY,
    PASTRY_WARMER,
    QR_PICKUP_SCANNER,
    SECURE_LOCKER_PICKUP
}

@Serializable
enum class LocationOperationalStatus {
    OPEN_24_7,
    OPEN,
    STATION_PARTIAL_OUTAGE,
    CLOSED
}

@Serializable
data class ServiceCapability(
    val capability: EquipmentCapability,
    val isActive: Boolean,
    val statusNote: String? = null
)

@Serializable
data class ZoeBrewLocation(
    val locationId: String,
    val displayName: String,
    val shortSelectorName: String,
    val addressLine: String,
    val city: String = "San Francisco",
    val postalCode: String = "94123",
    /** Null when the catalog has no rate for this store, which blocks checkout rather than guessing. */
    val taxRate: Double? = null,
    val distanceLabel: String,
    val coordinates: Coordinates,
    val timezone: String = "America/Los_Angeles",
    val hoursLabel: String,
    val statusOverline: String,
    val operationalStatus: LocationOperationalStatus,
    val estimatedPrepMinutes: Int,
    val estimatedWindowLabel: String,
    val primaryFormat: ServiceMode,
    val supportedServiceModes: List<ServiceMode>,
    val capabilities: List<ServiceCapability>,
    val fulfillmentBadgeSecondary: String,
    val activeMenuSummary: String,
    val stationInterruptionNotice: String? = null,
    val pickupInstructionsByMode: Map<ServiceMode, String>,
    /** Where to collect, by service mode, e.g. "Pickup Window 1". */
    val pickupPointByMode: Map<ServiceMode, String> = emptyMap(),
    val validTableTokens: List<String> = emptyList(),
    /** Codes posted at the drive-through arrival point. */
    val arrivalTokens: List<String> = emptyList(),
    val contactPhone: String = "(415) 555-0192",
    val isPlaceholder: Boolean = false,
    val accessibilityNote: String = "ADA step-free approach, tactile keypad & screen-reader QR guidance."
) {
    fun supportsEquipment(required: List<EquipmentCapability>): Boolean {
        val activeSet = capabilities.filter { it.isActive }.map { it.capability }.toSet()
        return required.all { it in activeSet }
    }

    val isTakingOrders: Boolean
        get() = !isPlaceholder && operationalStatus != LocationOperationalStatus.CLOSED

    /** The customer's saved mode if this store offers it, otherwise the store's main one. */
    fun serviceModeOrDefault(saved: ServiceMode?): ServiceMode =
        saved?.takeIf { it in supportedServiceModes } ?: primaryFormat

    fun pickupPointFor(mode: ServiceMode): String = pickupPointByMode[mode] ?: "Pickup point"

    fun pickupInstructionFor(mode: ServiceMode): String =
        pickupInstructionsByMode[mode]
            ?: pickupInstructionsByMode[primaryFormat]
            ?: "Scan your QR or enter your 4-digit pickup code on arrival."
}
