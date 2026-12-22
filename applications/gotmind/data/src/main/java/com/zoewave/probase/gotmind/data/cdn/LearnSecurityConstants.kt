package com.zoewave.probase.gotmind.data.cdn

object LearnSecurityConstants {
    const val CDN_BASE_URL: String = "https://cdn.gotmind.app/"
    const val PINNED_CDN_HOST: String = "cdn.gotmind.app"

    const val SUPPORTED_SCHEMA_VERSION: Int = 1

    const val TRUSTED_KEY_ID: String = "gotmind-learn-prod-01"
    const val PINNED_PUBLIC_KEY_B64: String = "fg+woovCKcHNRF9X0/GaoV6B3J8N1jXL47aWvPSjdRc="

    val PINNED_PUBLIC_KEYS: Map<String, String> = mapOf(
        TRUSTED_KEY_ID to PINNED_PUBLIC_KEY_B64
    )

    const val MAX_BUNDLE_COMPRESSED_BYTES: Long = 5L * 1024L * 1024L
    const val MAX_BUNDLE_DECOMPRESSED_BYTES: Long = 10L * 1024L * 1024L
}
