package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Signed CDN payload envelope mirroring KoColor's Ed25519 + SHA-256 + Zstd `.kpkg` contract.
 */
@Serializable
data class SignedPayloadEnvelope<T>(
    val data: T,
    val signature: String,
    @SerialName("package_version") val packageVersion: Int = 1,
    @SerialName("schema_version") val schemaVersion: Int = 1
)

@Serializable
data class ZoeBrewPackManifest(
    @SerialName("manifest_version") val manifestVersion: Int,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("compiler_version") val compilerVersion: String,
    @SerialName("key_id") val keyId: String,
    val packs: List<ZoeBrewPackInfo>
)

@Serializable
data class ZoeBrewPackInfo(
    val id: String,
    val name: String,
    val description: String,
    val version: Int,
    val publisher: String = "ZoeBrew Beverage House",
    val endpoint: String,
    @SerialName("item_count") val itemCount: Int,
    @SerialName("compressed_size_bytes") val compressedSizeBytes: Long,
    @SerialName("uncompressed_size_bytes") val uncompressedSizeBytes: Long,
    val sha256: String,
    val signature: String,
    @SerialName("schema_version") val schemaVersion: Int = 1
)

@Serializable
data class ZoeBrewCatalogBundle(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("catalog_version") val catalogVersion: Int = 1,
    val locations: List<ZoeBrewLocation>,
    val products: List<Product>,
    val rewardOffers: List<RewardOffer>,
    val rewardCatalogue: List<RewardCatalogueItem>,
    val academyLessons: List<AcademyLesson>
)
