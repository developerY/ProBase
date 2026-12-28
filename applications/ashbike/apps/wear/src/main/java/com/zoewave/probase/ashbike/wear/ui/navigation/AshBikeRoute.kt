package com.zoewave.probase.ashbike.wear.ui.navigation


// The parent interface for EVERYTHING in the Wear app
sealed interface AshBikeRoute {

    // --- ZONE 1: Core App Routes ---
    sealed interface Core : AshBikeRoute {
        data object HomePager : Core
        data class RideDetail(val rideId: String) : Core
        data class RideMap(val rideId: String) : Core
        data class Elevation(val rideId: String) : Core
    }

    // --- ZONE 2: Info Routes ---
    sealed interface Info : AshBikeRoute {
        data object Weather : Info
        data object WeeklyDistance : Info
        data object About : Info
    }
}
