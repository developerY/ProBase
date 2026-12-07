package com.seacatz.core.domain.model

import kotlinx.serialization.Serializable

/**
 * The seven non-motorized surface water sports supported in SeaCatz v1.0.
 * Motorized sports, fishing, swimming, diving, kayaking, canoeing, and rowing are explicitly out of scope.
 */
@Serializable
enum class ActivityType(
    val displayName: String,
    val shortName: String,
    val primaryDriversSummary: String,
) {
    WING_FOILING(
        displayName = "Wing Foiling",
        shortName = "Wing Foiling",
        primaryDriversSummary = "Sustained wind, gusts, swell/chop, depth, current",
    ),
    SURFING(
        displayName = "Surfing",
        shortName = "Surfing",
        primaryDriversSummary = "Swell height/period/direction, local wind, tide",
    ),
    KITESURFING(
        displayName = "Kitesurfing",
        shortName = "Kitesurfing",
        primaryDriversSummary = "Sustained wind, gusts, direction, launch corridor",
    ),
    WINDSURFING(
        displayName = "Windsurfing",
        shortName = "Windsurfing",
        primaryDriversSummary = "Wind range, gust spread, wave/chop state, current",
    ),
    PARAWING(
        displayName = "Parawing",
        shortName = "Parawing",
        primaryDriversSummary = "Wind, gusts, swell/downwind potential, exit points",
    ),
    PADDLEBOARDING_SUP(
        displayName = "Paddleboarding (SUP)",
        shortName = "SUP",
        primaryDriversSummary = "Low wind/gusts, offshore risk, current, water quality",
    ),
    SAILING(
        displayName = "Sailing",
        shortName = "Sailing",
        primaryDriversSummary = "Wind speed/shifts, sea state, tides/currents, visibility",
    );

    fun defaultPrepChecklist(): List<String> = when (this) {
        WING_FOILING -> listOf(
            "Inspect wing & waist leash",
            "Wear impact vest / PFD & helmet",
            "Confirm downwind exit & dry-bag phone",
        )
        SURFING -> listOf(
            "Check board leash, fins & wax",
            "Inspect rip currents & entry/exit channel",
            "Confirm tide shift timing & wetsuit thickness",
        )
        KITESURFING -> listOf(
            "Inspect kite lines, bridle & quick-release",
            "Verify launch/landing corridor & downwind obstacles",
            "Wear harness hook knife, impact vest & helmet",
        )
        WINDSURFING -> listOf(
            "Inspect boom, mast base & universal joint",
            "Check harness lines & uphaul condition",
            "Confirm wind direction shift & shorebreak return",
        )
        PARAWING -> listOf(
            "Inspect parawing bridle lines & stowage pack",
            "Confirm foil depth clearance & downwind exit points",
            "Wear PFD, helmet & carry waterproof VHF/phone",
        )
        PADDLEBOARDING_SUP -> listOf(
            "Check coiled leash & quick-release waist belt",
            "Verify offshore wind gusts & sheltered return route",
            "Wear PFD & carry whistle/hydration",
        )
        SAILING -> listOf(
            "Review official notices to mariners & VHF Ch 16",
            "Inspect reefing lines, lifejackets & tether points",
            "Verify tidal gate timing & alternate shelter port",
        )
    }
}
