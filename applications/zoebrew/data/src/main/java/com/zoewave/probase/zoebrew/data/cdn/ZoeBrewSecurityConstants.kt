package com.zoewave.probase.zoebrew.data.cdn

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Cryptographic trust anchors and CDN safety bounds for ZoeBrew `.kpkg` catalog sync,
 * modeled directly on KoColor's hardened Cloudflare Pages CDN pipeline.
 */
object ZoeBrewSecurityConstants {
    const val PRIMARY_CDN_ENDPOINT = "https://zoebrew-catalog-cdn.pages.dev/inventory/dist/"
    const val CUSTOM_DOMAIN_CDN_ENDPOINT = "https://cdn.zoebrew.com/inventory/dist/"

    val CDN_ENDPOINTS: List<String> = listOf(
        PRIMARY_CDN_ENDPOINT,
        CUSTOM_DOMAIN_CDN_ENDPOINT
    )

    val TRUSTED_CDN_HOSTS: Set<String> = buildSet {
        CDN_ENDPOINTS.mapNotNullTo(this) { it.toHttpUrlOrNull()?.host }
        add("images.unsplash.com")
    }

    const val ZOEBREW_TRUSTED_KEY_ID = "zoebrew-catalog-prod-01"

    /**
     * Pinned 32-byte Ed25519 public key (hex-encoded) for verifying signed ZoeBrew
     * `manifest.json` envelopes and `.kpkg` Zstd catalog bundles.
     */
    const val ZOEBREW_ROOT_PUBLIC_KEY_HEX =
        "cb2958775e659815c07275134366f9702dc7a8c542c61faf41b9b340f9957ce5"

    val TRUSTED_KEYS: Map<String, String> = mapOf(
        ZOEBREW_TRUSTED_KEY_ID to ZOEBREW_ROOT_PUBLIC_KEY_HEX
    )

    const val SUPPORTED_SCHEMA_VERSION = 1
    const val MAX_COMPRESSED_PACKAGE_BYTES = 16L * 1024L * 1024L // 16 MB
    const val MAX_DECOMPRESSED_PACKAGE_BYTES = 48L * 1024L * 1024L // 48 MB
    val ZSTD_MAGIC_HEADER = byteArrayOf(0x28.toByte(), 0xB5.toByte(), 0x2F.toByte(), 0xFD.toByte())
}
