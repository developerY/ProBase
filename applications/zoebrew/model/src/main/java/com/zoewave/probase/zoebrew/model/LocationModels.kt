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
    val taxRate: Double = 0.094118,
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
    val validTableTokens: List<String> = emptyList(),
    val contactPhone: String = "(415) 555-0192",
    val isPlaceholder: Boolean = false,
    val accessibilityNote: String = "ADA step-free approach, tactile keypad & screen-reader QR guidance."
) {
    fun supportsEquipment(required: List<EquipmentCapability>): Boolean {
        val activeSet = capabilities.filter { it.isActive }.map { it.capability }.toSet()
        return required.all { it in activeSet }
    }

    fun pickupInstructionFor(mode: ServiceMode): String =
        pickupInstructionsByMode[mode]
            ?: pickupInstructionsByMode[primaryFormat]
            ?: "Scan your QR or enter your 4-digit pickup code on arrival."
}
