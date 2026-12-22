package com.zoewave.probase.kocolor.features.starterpack.data

import android.content.Context
import android.util.Log
import com.github.luben.zstd.Zstd
import com.zoewave.probase.core.model.ritual.ChemistryBase
import com.zoewave.probase.core.model.ritual.ClothingCategory
import com.zoewave.probase.core.model.ritual.ClothingItem
import com.zoewave.probase.core.model.ritual.CosmeticItem
import com.zoewave.probase.core.model.ritual.Coverage
import com.zoewave.probase.core.model.ritual.Finish
import com.zoewave.probase.core.model.ritual.Formality
import com.zoewave.probase.core.model.ritual.Formulation
import com.zoewave.probase.core.model.ritual.InventorySource
import com.zoewave.probase.core.model.ritual.MacroCategory
import com.zoewave.probase.core.model.ritual.MicroCategory
import com.zoewave.probase.core.model.ritual.Provenance
import com.zoewave.probase.core.model.ritual.Temperature
import com.zoewave.probase.core.model.ritual.VerificationState
import com.zoewave.probase.kocolor.features.starterpack.data.remote.KocolorApiService
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.KcpsPayload
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackItemDto
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackManifest
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ProductEditorialNotes
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.SignedPayloadEnvelope
import com.zoewave.probase.kocolor.features.starterpack.domain.security.SignatureVerifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.HashingSink
import okio.Source
import okio.buffer
import okio.sink
import okio.source
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StarterPackRepository @Inject constructor(
    private val apiService: KocolorApiService,
    private val verifier: SignatureVerifier,
    private val json: Json,
    @ApplicationContext private val context: Context
) {
    private var searchIndexCache: Map<String, List<String>>? = null
    private val httpClient = OkHttpClient()
    private val packKeyIdByPackId = ConcurrentHashMap<String, String>()

    private companion object {
        const val TAG = "StarterPackRepo"
        const val MAX_PACKAGE_SIZE = 32 * 1024 * 1024L // 32 MB safety limit
        const val BUNDLED_ZOENUDE_ROOT = "zoenude"
        const val CDN_DIST_PREFIX = "https://kocolor-cdn.pages.dev/inventory/dist/"
        const val ASSET_ZOENUDE_PREFIX = "file:///android_asset/zoenude/"
        val CDN_ENDPOINTS = listOf(
            "https://kocolor-fashion-cdn.pages.dev/inventory/dist/",
            "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/",
            "https://zoenude-cdn.pages.dev/inventory/dist/"
        )
        val ZSTD_MAGIC = byteArrayOf(0x28.toByte(), 0xB5.toByte(), 0x2F.toByte(), 0xFD.toByte())
    }

    suspend fun getSearchIndex(): Map<String, List<String>> = withContext(Dispatchers.IO) {
        searchIndexCache?.let { return@withContext it }

        val remoteIndex = LinkedHashMap<String, List<String>>()
        CDN_ENDPOINTS.forEach { endpoint ->
            try {
                val index = apiService.getSearchIndexRaw("${endpoint}search_index.json")
                remoteIndex.putAll(index)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore failure for a single endpoint
            }
        }
        val bundledIndex = loadBundledSearchIndex()
        val merged = LinkedHashMap<String, List<String>>(remoteIndex.size + bundledIndex.size).apply {
            putAll(bundledIndex)
            putAll(remoteIndex)
        }
        searchIndexCache = merged
        merged
    }

    private fun loadBundledSearchIndex(): Map<String, List<String>> = runCatching {
        val raw = openBundledAssetText("$BUNDLED_ZOENUDE_ROOT/search_index.json") ?: return emptyMap()
        json.decodeFromString<Map<String, List<String>>>(raw)
    }.getOrDefault(emptyMap())

    suspend fun getManifest(): SignedPayloadEnvelope<PackManifest> = withContext(Dispatchers.IO) {
        val bundledResult = runCatching { loadVerifiedBundledZoeNudeManifest() }
        val remoteEnvelopes = mutableListOf<SignedPayloadEnvelope<PackManifest>>()
        
        CDN_ENDPOINTS.forEach { endpoint ->
            try {
                val responseBody = apiService.getManifestRaw("${endpoint}manifest.json")
                remoteEnvelopes.add(verifyAndDecodeManifestEnvelope(responseBody.string()))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore failure for a single endpoint
            }
        }

        val bundledEnvelope = bundledResult.getOrNull()

        // Early return if nothing fetched
        if (remoteEnvelopes.isEmpty() && bundledEnvelope == null) {
            throw PackException.ManifestException("Unable to load catalog manifest from any CDN or local bundle.")
        }

        val mergedPacksById = LinkedHashMap<String, PackInfo>()
        val baseEnvelope = remoteEnvelopes.firstOrNull() ?: bundledEnvelope!!
        
        remoteEnvelopes.forEach { env ->
            env.data.packs.forEach { pack ->
                mergedPacksById[pack.id] = pack // Keep URL intact as it will be downloaded from the respective CDN
            }
        }
        
        if (bundledEnvelope != null) {
            bundledEnvelope.data.packs.forEach { pack ->
                if (!mergedPacksById.containsKey(pack.id)) {
                    mergedPacksById[pack.id] = localizeBundledPackUrls(pack)
                }
            }
        }

        baseEnvelope.copy(
            data = baseEnvelope.data.copy(packs = mergedPacksById.values.toList())
        )
    }

    private fun loadVerifiedBundledZoeNudeManifest(): SignedPayloadEnvelope<PackManifest>? {
        val rawJson = openBundledAssetText("$BUNDLED_ZOENUDE_ROOT/manifest.json") ?: return null
        return verifyAndDecodeManifestEnvelope(rawJson)
    }

    internal fun verifyAndDecodeManifestEnvelope(rawJson: String): SignedPayloadEnvelope<PackManifest> {
        // 1. Parse the envelope structure once to get signature and metadata
        val envelope: SignedPayloadEnvelope<JsonElement> = json.decodeFromString(rawJson)

        // 2. Trust Bootstrap: Extract the EXACT "data" string from the raw JSON
        val dataPart = extractDataProperty(rawJson)
        val rawDataBytes = dataPart.toByteArray(Charsets.UTF_8)

        // 3. Root of Trust Keyring Verification
        val keyId = envelope.data.jsonObject["key_id"]?.jsonPrimitive?.contentOrNull
        if (keyId == null || !SecurityConstants.TRUSTED_KEYS.containsKey(keyId)) {
            Log.e(TAG, "getManifest: Untrusted key_id! Got $keyId")
            throw PackException.SignatureException("Trust Bootstrap Failed: Key ID '$keyId' is not trusted!")
        }

        if (!verifier.verifyWithKeyId(rawDataBytes, envelope.signature, "", keyId)) {
            Log.e(TAG, "getManifest: Signature verification failed for keyId=$keyId!")
            throw PackException.SignatureException("Trust Bootstrap Failed: Manifest signature is invalid!")
        }

        val manifest: PackManifest = json.decodeFromJsonElement(envelope.data)
        manifest.packs.forEach { pack ->
            packKeyIdByPackId[pack.id] = keyId
        }

        return SignedPayloadEnvelope(
            data = manifest,
            signature = envelope.signature,
            packageVersion = envelope.packageVersion,
            schemaVersion = envelope.schemaVersion
        )
    }

    suspend fun fetchVerifiedPackage(packInfo: PackInfo): KcpsPayload = withContext(Dispatchers.IO) {
        Log.d(TAG, "fetchVerifiedPackage: Starting secure verification stream for ${packInfo.id}")

        val tempFile = File(context.cacheDir, "${packInfo.id}-temp.kpkg")
        val resolvedKeyId = packKeyIdByPackId[packInfo.id]
            ?: if (CatalogBrand.isZoeNudePack(packInfo)) {
                SecurityConstants.ZOENUDE_TRUSTED_KEY_ID
            } else {
                SecurityConstants.KOCOLOR_TRUSTED_KEY_ID
            }

        try {
            // 1. Stream binary from bundled Sovereign asset vault (if present) or remote CDN
            val bundledSource: Source? = openBundledAssetSource("$BUNDLED_ZOENUDE_ROOT/${packInfo.endpoint}")
            val hashingSink = HashingSink.sha256(tempFile.sink())
            var streamedBytes = 0L

            if (bundledSource != null) {
                bundledSource.use { source ->
                    hashingSink.buffer().use { sink ->
                        streamedBytes = sink.writeAll(source)
                    }
                }
            } else {
                val responseBody = try {
                    apiService.downloadPackageBinary(packInfo.endpoint)
                } catch (e: Exception) {
                    throw PackException.DownloadException("Failed to download package from ${packInfo.endpoint}", e)
                }
                responseBody.source().use { source ->
                    hashingSink.buffer().use { sink ->
                        streamedBytes = sink.writeAll(source)
                    }
                }
            }

            // 3. Size Validation (Early rejection)
            if (streamedBytes != packInfo.compressedSizeBytes) {
                throw PackException.IntegrityException("Size mismatch! Expected ${packInfo.compressedSizeBytes}, got $streamedBytes")
            }
            if (streamedBytes > MAX_PACKAGE_SIZE) {
                throw PackException.IntegrityException("Package exceeds maximum allowed size of 32MB.")
            }

            // 4. Integrity Check (SHA-256) - Detect accidental corruption
            val actualHash = hashingSink.hash.hex()
            if (!actualHash.equals(packInfo.sha256, ignoreCase = true)) {
                throw PackException.IntegrityException("Integrity check failed for ${packInfo.id}. Hash mismatch.")
            }

            // 5. Authenticity Check (Ed25519) - Prove publisher identity
            val isAuthentic = tempFile.source().use { source ->
                verifier.verifyWithKeyId(source, packInfo.signature, resolvedKeyId)
            }
            if (!isAuthentic) {
                throw PackException.SignatureException("Authenticity verification failed for ${packInfo.id}. Signature is invalid.")
            }

            // 6. Version Negotiation
            if (packInfo.packageFormatVersion > 1) {
                throw PackException.VersionMismatchException("Unsupported package format version: ${packInfo.packageFormatVersion}")
            }
            if (packInfo.schemaVersion > 1) {
                throw PackException.SchemaException("Schema version ${packInfo.schemaVersion} too new for this client.")
            }

            // 7. Algorithm Validation
            if (packInfo.compressionAlgorithm != "zstd") {
                throw PackException.VersionMismatchException("Unsupported compression algorithm: ${packInfo.compressionAlgorithm}")
            }

            // 8. Header Check (Zstd Magic Bytes)
            val fileBytes = tempFile.readBytes()
            if (!isZstdHeader(fileBytes)) {
                throw PackException.IntegrityException("Binary is not a valid Zstd archive.")
            }

            // 9. Decompress (Verify-First Rule enforced: decompression ONLY after successful verification)
            if (packInfo.uncompressedSizeBytes > MAX_PACKAGE_SIZE) {
                throw PackException.IntegrityException("Uncompressed payload too large (>32MB). Possible JSON bomb.")
            }

            val decompressedBytes = try {
                Zstd.decompress(fileBytes, packInfo.uncompressedSizeBytes.toInt())
            } catch (e: Exception) {
                throw PackException.IntegrityException("Decompression failed. Binary might be corrupt.")
            }

            // 10. Parse & Validate
            val response: KcpsPayload = try {
                val jsonString = String(decompressedBytes, Charsets.UTF_8)
                json.decodeFromString(jsonString)
            } catch (e: Exception) {
                throw PackException.SchemaException("Failed to parse decompressed JSON payload.")
            }

            if (response.schemaVersion > 1) {
                throw PackException.SchemaException("Payload schema version ${response.schemaVersion} too new for this client.")
            }

            localizeBundledPayloadUrls(response)
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    suspend fun getPackItems(packId: String): List<PackItemDto> {
        val manifest = getManifest().data
        val packInfo = manifest.packs.find { it.id == packId }
            ?: throw PackException.ManifestException("Pack $packId not found in manifest.")

        val payload = fetchVerifiedPackage(packInfo)
        return payload.cosmetics + payload.clothing
    }

    suspend fun getProductEditorialNotes(productId: String): Result<ProductEditorialNotes> = withContext(Dispatchers.IO) {
        runCatching {
            val bundledNotes = openBundledAssetText("$BUNDLED_ZOENUDE_ROOT/notes/$productId.notes.json")
            if (bundledNotes != null) {
                json.decodeFromString<ProductEditorialNotes>(bundledNotes)
            } else {
                apiService.getProductNotes(productId)
            }
        }
    }

    private fun openBundledAssetText(assetPath: String): String? = runCatching {
        context.assets?.open(assetPath)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()

    private fun openBundledAssetSource(assetPath: String): Source? = runCatching {
        context.assets?.open(assetPath)?.source()
    }.getOrNull()

    private fun bundledAssetExists(relativeUnderZoeNude: String): Boolean = runCatching {
        context.assets?.open("$BUNDLED_ZOENUDE_ROOT/$relativeUnderZoeNude")?.use { true } ?: false
    }.getOrDefault(false)

    private fun localizeImageUrlIfBundled(url: String?): String? {
        if (url.isNullOrBlank()) return url
        
        // Handle both legacy absolute URLs and modern relative paths
        val relative = if (url.startsWith(CDN_DIST_PREFIX)) url.removePrefix(CDN_DIST_PREFIX) else url
        
        return if (bundledAssetExists(relative)) {
            "$ASSET_ZOENUDE_PREFIX$relative"
        } else {
            if (!url.startsWith("http")) "$CDN_DIST_PREFIX$relative" else url
        }
    }

    private fun localizeBundledPackUrls(pack: PackInfo): PackInfo {
        return pack.copy(
            heroImageUrl = localizeImageUrlIfBundled(pack.heroImageUrl)
        )
    }

    private fun localizeBundledPayloadUrls(payload: KcpsPayload): KcpsPayload {
        return payload.copy(
            cosmetics = payload.cosmetics.map { item ->
                item.copy(
                    imageUrl = localizeImageUrlIfBundled(item.imageUrl) ?: item.imageUrl,
                    thumbnailUrl = localizeImageUrlIfBundled(item.thumbnailUrl) ?: item.thumbnailUrl
                )
            },
            clothing = payload.clothing.map { item ->
                item.copy(
                    imageUrl = localizeImageUrlIfBundled(item.imageUrl) ?: item.imageUrl,
                    thumbnailUrl = localizeImageUrlIfBundled(item.thumbnailUrl) ?: item.thumbnailUrl
                )
            }
        )
    }

    private fun isZstdHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        return bytes[0] == ZSTD_MAGIC[0] && bytes[1] == ZSTD_MAGIC[1] &&
            bytes[2] == ZSTD_MAGIC[2] && bytes[3] == ZSTD_MAGIC[3]
    }

    /**
     * Extracts the raw JSON string for the "data" property from a SignedPayloadEnvelope.
     */
    internal fun extractDataProperty(rawJson: String): String {
        val dataKey = "\"data\":"
        val startIdx = rawJson.indexOf(dataKey)
        if (startIdx == -1) throw PackException.ManifestException("Manifest missing 'data' field.")

        val valueStart = startIdx + dataKey.length

        var actualStart = -1
        for (i in valueStart until rawJson.length) {
            if (rawJson[i] == '{' || rawJson[i] == '[') {
                actualStart = i
                break
            }
        }
        if (actualStart == -1) throw PackException.ManifestException("Manifest 'data' field has invalid format.")

        var braceCount = 0
        var inQuote = false
        var escaped = false

        for (i in actualStart until rawJson.length) {
            val char = rawJson[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (char == '\\') {
                escaped = true
            } else if (char == '"') {
                inQuote = !inQuote
            } else if (!inQuote) {
                if (char == '{' || char == '[') braceCount++
                else if (char == '}' || char == ']') {
                    braceCount--
                    if (braceCount == 0) return rawJson.substring(actualStart, i + 1)
                }
            }
        }
        throw PackException.ManifestException("Malformed JSON: Unbalanced braces in 'data' field.")
    }

    /**
     * Map pack items to domain models with appropriate provenance.
     */
    fun mapToDomainItems(payload: KcpsPayload, packInfo: PackInfo): Pair<List<CosmeticItem>, List<ClothingItem>> {
        val provenance = Provenance(
            packId = packInfo.id,
            packageVersion = packInfo.version.toString(),
            schemaVersion = packInfo.schemaVersion,
            publisher = packInfo.publisher,
            packageHash = packInfo.sha256,
            installedAtTimestamp = System.currentTimeMillis(),
            verificationState = VerificationState.VERIFIED
        )

        val sourceType = try {
            InventorySource.valueOf(packInfo.packType)
        } catch (e: Exception) {
            InventorySource.UNKNOWN
        }

        val cosmetics = payload.cosmetics.map { dto ->
            val isZoeNude = dto.brand.contains("Zoe Nude", ignoreCase = true) || dto.id.startsWith("zn-")
            CosmeticItem(
                remoteId = dto.id,
                name = dto.name,
                brand = dto.brand,
                macroCategory = try { MacroCategory.valueOf(dto.macroCategory.uppercase()) } catch (e: Exception) { MacroCategory.COMPLEXION },
                microCategory = try { MicroCategory.valueOf(dto.microCategory.uppercase()) } catch (e: Exception) { MicroCategory.FOUNDATION },
                formulation = dto.formulation?.let { try { Formulation.valueOf(it.uppercase()) } catch (e: Exception) { Formulation.UNKNOWN } } ?: Formulation.UNKNOWN,
                chemistryBase = dto.chemistryBase?.let { try { ChemistryBase.valueOf(it.uppercase()) } catch (e: Exception) { ChemistryBase.UNKNOWN } } ?: ChemistryBase.UNKNOWN,
                finish = dto.finish?.let { try { Finish.valueOf(it.uppercase()) } catch (e: Exception) { Finish.UNKNOWN } } ?: Finish.UNKNOWN,
                coverage = dto.coverage?.let { try { Coverage.valueOf(it.uppercase()) } catch (e: Exception) { Coverage.NOT_APPLICABLE } } ?: Coverage.NOT_APPLICABLE,
                temperature = dto.temperature?.let { try { Temperature.valueOf(it.uppercase()) } catch (e: Exception) { Temperature.UNKNOWN } } ?: Temperature.UNKNOWN,
                colorHex = dto.colorHex,
                shadeName = dto.shadeName,
                imageUrl = dto.imageUrl,
                notes = dto.notes,
                instructions = dto.instructions,
                price = dto.price,
                volume = dto.volume,
                paoMonths = dto.paoMonths,
                expiryDate = dto.expiryDate,
                heroIngredient = dto.calculatedHeroActives.firstOrNull(),
                ingredients = dto.ingredients,
                allergens = dto.allergens,
                ecoScore = if (isZoeNude) "A" else null,
                isVegan = dto.isVegan,
                isCrueltyFree = dto.isCrueltyFree,
                recyclingInstructions = if (isZoeNude) "Zero-Plastic Moso Bamboo Bio-Resin Vessel" else null,
                fdaDataVerified = dto.fdaDataVerified,
                sourceType = sourceType,
                sourceName = packInfo.name,
                sourcePackId = packInfo.id,
                provenance = provenance,

                // --- Engine Enrichment (Calculated at Compile Time) ---
                calculatedChemistryPhase = dto.calculatedChemistryPhase,
                calculatedCielabL = dto.cielab?.getOrNull(0)?.toDouble(),
                calculatedCielabA = dto.cielab?.getOrNull(1)?.toDouble(),
                calculatedCielabB = dto.cielab?.getOrNull(2)?.toDouble(),
                calculatedHueAngle = null,
                blurhash = dto.blurhash,
                isSiliconeFree = dto.calculatedSafetyFlags?.isSiliconeFree,
                isParabenFree = dto.calculatedSafetyFlags?.isParabenFree,
                isSulfateFree = dto.calculatedSafetyFlags?.isSulfateFree,
                heroActives = dto.calculatedHeroActives,
                calculatedUnitPrice = dto.calculatedUnitPrice,
                searchTokens = dto.calculatedSearchTokens
            )
        }

        val clothing = payload.clothing.map { dto ->
            val mappedCategory = when (dto.microCategory.uppercase()) {
                "SHIRT" -> ClothingCategory.TOPS
                "PANTS" -> ClothingCategory.BOTTOMS
                "SHOES" -> ClothingCategory.SHOES
                "OUTERWEAR" -> ClothingCategory.OUTERWEAR
                "ACTIVEWEAR" -> ClothingCategory.ACTIVEWEAR
                "DRESS" -> ClothingCategory.DRESSES
                "ONE_PIECE" -> ClothingCategory.DRESSES
                "ACCESSORY" -> ClothingCategory.ACCESSORIES
                "BAG" -> ClothingCategory.ACCESSORIES
                "HAT" -> ClothingCategory.ACCESSORIES
                "JEWELRY" -> ClothingCategory.ACCESSORIES
                else -> {
                    try {
                        ClothingCategory.valueOf(dto.macroCategory.uppercase())
                    } catch (e: Exception) {
                        if (dto.macroCategory.uppercase() == "APPAREL") ClothingCategory.TOPS
                        else if (dto.macroCategory.uppercase() == "ACCESSORIES" || dto.macroCategory.uppercase() == "ACCESSORY") ClothingCategory.ACCESSORIES
                        else ClothingCategory.OTHER
                    }
                }
            }

            ClothingItem(
                remoteId = dto.id,
                name = dto.name,
                brand = dto.brand,
                category = mappedCategory,
                formality = dto.formality?.let { try { Formality.valueOf(it.uppercase()) } catch (e: Exception) { Formality.CASUAL } } ?: Formality.CASUAL,
                colorHex = dto.colorHex,
                size = dto.volume,
                material = if (dto.ingredients.isNotEmpty()) dto.ingredients.joinToString(", ") else dto.material,
                price = dto.price,
                imageUrl = dto.imageUrl,
                dominantHex = dto.dominantHex,
                vibrantHex = dto.vibrantHex,
                mutedHex = dto.mutedHex,
                paletteHexes = dto.paletteHexes,
                colorTemperature = dto.colorTemperature,
                seasonalPalette = dto.seasonalPalette,
                contrastLevel = dto.contrastLevel,
                koColorGroup = dto.koColorGroup,
                sourceType = sourceType,
                sourceName = packInfo.name,
                sourcePackId = packInfo.id,
                provenance = provenance,

                // --- Engine Enrichment (Calculated at Compile Time) ---
                blurhash = dto.blurhash,
                searchTokens = dto.calculatedSearchTokens
            )
        }

        return Pair(cosmetics, clothing)
    }

    fun prefetchImages(payload: KcpsPayload) {
        val prioritizedUrls = payload.cosmetics.take(12).map { it.imageUrl } +
            payload.clothing.take(12).map { it.imageUrl }
        prefetchUrls(prioritizedUrls)
    }

    fun prefetchUrls(urls: List<String>) {
        urls.take(24).forEach { url ->
            if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) return@forEach
            val request = Request.Builder()
                .url(url)
                .head()
                .build()

            httpClient.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {}
                override fun onResponse(call: Call, response: Response) {
                    response.close()
                }
            })
        }
    }
}
