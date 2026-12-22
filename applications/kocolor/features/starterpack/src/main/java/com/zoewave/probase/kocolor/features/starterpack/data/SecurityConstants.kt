package com.zoewave.probase.kocolor.features.starterpack.data

object SecurityConstants {
    /**
     * The official KoColor Root Public Key for Ed25519 signature verification.
     * This is the "Root of Trust" for the remote KoColor CDN package ecosystem.
     */
    const val KOCOLOR_ROOT_PUBLIC_KEY = "cb2958775e659815c07275134366f9702dc7a8c542c61faf41b9b340f9957ce5"
    const val KOCOLOR_TRUSTED_KEY_ID = "atelier-prod-01"

    /**
     * The official Zoe Nude Cosmetics Root Public Key for Ed25519 signature verification
     * of Zoe Nude `.kpkg` archives and signed catalog manifests.
     */
    const val ZOENUDE_ROOT_PUBLIC_KEY = "d8fcee05ce89663e80e53f77cfb4761e12d64743a1313499fc0206cae772b409"
    const val ZOENUDE_TRUSTED_KEY_ID = "zoenude-atelier-01"

    /**
     * Pinned keyring mapping trusted key IDs to their Ed25519 public keys (hex-encoded 32 bytes).
     */
    val TRUSTED_KEYS: Map<String, String> = mapOf(
        KOCOLOR_TRUSTED_KEY_ID to KOCOLOR_ROOT_PUBLIC_KEY,
        ZOENUDE_TRUSTED_KEY_ID to ZOENUDE_ROOT_PUBLIC_KEY
    )
}
