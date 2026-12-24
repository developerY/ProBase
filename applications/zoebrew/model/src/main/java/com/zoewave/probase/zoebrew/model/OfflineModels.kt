package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppAvailabilityMode {
    ONLINE_LIVE,
    OFFLINE_CACHED,
    OFFLINE_FIRST_BOOT
}

@Serializable
enum class CatalogOrigin {
    NONE,
    VERIFIED_CDN,
    ALPHA_LOCAL_SEED
}
