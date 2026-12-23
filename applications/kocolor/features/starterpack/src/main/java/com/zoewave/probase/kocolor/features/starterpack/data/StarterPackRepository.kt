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
import com.zoewave.probase.kocolor.features.starterpack.di.StarterPackCdnClient
import com.zoewave.probase.kocolor.features.starterpack.domain.security.SignatureVerifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.HashingSink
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
    @ApplicationContext private val context: Context,
    @StarterPackCdnClient private val httpClient: OkHttpClient
) {
    private var searchIndexCache: Map<String, List<String>>? = null
    private val packKeyIdByPackId = ConcurrentHashMap<String, String>()
    private val packBaseUrlByPackId = ConcurrentHashMap<String, String>()
    private val productBaseUrlByProductId = ConcurrentHashMap<String, String>()

    companion object {
        private const val TAG = "StarterPackRepo"
        private const val MAX_PACKAGE_SIZE = 32 * 1024 * 1024L // 32 MB safety limit
        private const val LEGACY_CDN_DIST_PREFIX = "https://kocolor-cdn.pages.dev/inventory/dist/"

        const val FASHION_CDN_ENDPOINT = "https://kocolor-fashion-cdn.pages.dev/inventory/dist/"
        const val COSMETICS_CDN_ENDPOINT = "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/"
        const val ZOENUDE_CDN_ENDPOINT = "https://zoenude-cdn.pages.dev/inventory/dist/"

        val CDN_ENDPOINTS = listOf(
            FASHION_CDN_ENDPOINT,
            COSMETICS_CDN_ENDPOINT,
            ZOENUDE_CDN_ENDPOINT
        )

        val TRUSTED_CDN_HOSTS: Set<String> = buildSet {
            CDN_ENDPOINTS.mapNotNullTo(this) { it.toHttpUrlOrNull()?.host }
            add("cdn.kocolor.com")
        }

        private val FASHION_SKU_PREFIXES = listOf(
            "kc-active-",
            "kc-dresses-",
            "kc-outerwear-",
            "kc-pants-",
            "kc-shirts-",
            "kc-shoes-"
        )

        private val ZSTD_MAGIC = byteArrayOf(0x28.toByte(), 0xB5.toByte(), 0x2F.toByte(), 0xFD.toByte())
    }

    suspend fun getSearchIndex(): Map<String, List<String>> = withContext(Dispatchers.IO) {
        searchIndexCache?.let { return@withContext it }

        val remoteIndex = LinkedHashMap<String, List<String>>()
        CDN_ENDPOINTS.forEach { endpoint ->
            val normalizedBase = normalizeBaseUrl(endpoint)
            try {
                val index = apiService.getSearchIndexRaw("${normalizedBase}search_index.json")
                index.keys.forEach { productId ->
                    productBaseUrlByProductId[productId] = normalizedBase
                }
                remoteIndex.putAll(index)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "getSearchIndex: Failed to fetch search_index.json from $normalizedBase", e)
            }
        }

        if (remoteIndex.isNotEmpty()) {
            searchIndexCache = remoteIndex
        }
        remoteIndex
    }

    suspend fun getManifest(): SignedPayloadEnvelope<PackManifest> = withContext(Dispatchers.IO) {
        val remoteEnvelopes = mutableListOf<Pair<String, SignedPayloadEnvelope<PackManifest>>>()

        CDN_ENDPOINTS.forEach { endpoint ->
            val normalizedBase = normalizeBaseUrl(endpoint)
            try {
                val responseBody = apiService.getManifestRaw("${normalizedBase}manifest.json")
                val rawJson = responseBody.use { it.string() }
                val verifiedEnvelope = verifyAndDecodeManifestEnvelope(rawJson)
                remoteEnvelopes.add(normalizedBase to verifiedEnvelope)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "getManifest: Failed to load manifest from $normalizedBase", e)
            }
        }

        if (remoteEnvelopes.isEmpty()) {
            throw PackException.ManifestException("Unable to load verified catalog manifest from any configured CDN.")
        }

        val mergedPacksById = LinkedHashMap<String, PackInfo>()
        val baseEnvelope = remoteEnvelopes.first().second

        remoteEnvelopes.forEach { (cdnBaseUrl, env) ->
            env.data.packs.forEach { pack ->
                packBaseUrlByPackId[pack.id] = cdnBaseUrl
                mergedPacksById[pack.id] = resolvePackUrls(pack, cdnBaseUrl)
            }
        }

        baseEnvelope.copy(
            data = baseEnvelope.data.copy(packs = mergedPacksById.values.toList())
        )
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
        val originBaseUrl = resolvePackBaseUrl(packInfo)
        val downloadUrl = resolveUrlAgainstBase(packInfo.endpoint, originBaseUrl) ?: packInfo.endpoint
        val resolvedKeyId = packKeyIdByPackId[packInfo.id] ?: inferTrustedKeyIdForPack(packInfo)

        try {
            // 1. Stream binary from the pack's origin CDN
            val hashingSink = HashingSink.sha256(tempFile.sink())
            var streamedBytes = 0L

            val responseBody = try {
                apiService.downloadPackageBinary(downloadUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw PackException.DownloadException("Failed to download package from $downloadUrl", e)
            }

            responseBody.use { body ->
                body.source().use { source ->
                    hashingSink.buffer().use { sink ->
                        streamedBytes = sink.writeAll(source)
                    }
                }
            }

            // 2. Size Validation (Early rejection)
            if (streamedBytes != packInfo.compressedSizeBytes) {
                throw PackException.IntegrityException("Size mismatch! Expected ${packInfo.compressedSizeBytes}, got $streamedBytes")
            }
            if (streamedBytes > MAX_PACKAGE_SIZE) {
                throw PackException.IntegrityException("Package exceeds maximum allowed size of 32MB.")
            }

            // 3. Integrity Check (SHA-256) - Detect accidental corruption
            val actualHash = hashingSink.hash.hex()
            if (!actualHash.equals(packInfo.sha256, ignoreCase = true)) {
                throw PackException.IntegrityException("Integrity check failed for ${packInfo.id}. Hash mismatch.")
            }

            // 4. Authenticity Check (Ed25519) - Prove publisher identity
            val isAuthentic = tempFile.source().use { source ->
                verifier.verifyWithKeyId(source, packInfo.signature, resolvedKeyId)
            }
            if (!isAuthentic) {
                throw PackException.SignatureException("Authenticity verification failed for ${packInfo.id}. Signature is invalid.")
            }

            // 5. Version Negotiation
            if (packInfo.packageFormatVersion > 1) {
                throw PackException.VersionMismatchException("Unsupported package format version: ${packInfo.packageFormatVersion}")
            }
            if (packInfo.schemaVersion > 1) {
                throw PackException.SchemaException("Schema version ${packInfo.schemaVersion} too new for this client.")
            }

            // 6. Algorithm Validation
            if (packInfo.compressionAlgorithm != "zstd") {
                throw PackException.VersionMismatchException("Unsupported compression algorithm: ${packInfo.compressionAlgorithm}")
            }

            // 7. Header Check (Zstd Magic Bytes)
            val fileBytes = tempFile.readBytes()
            if (!isZstdHeader(fileBytes)) {
                throw PackException.IntegrityException("Binary is not a valid Zstd archive.")
            }

            // 8. Decompress (Verify-First Rule enforced: decompression ONLY after successful verification)
            if (packInfo.uncompressedSizeBytes > MAX_PACKAGE_SIZE) {
                throw PackException.IntegrityException("Uncompressed payload too large (>32MB). Possible JSON bomb.")
            }

            val decompressedBytes = try {
                Zstd.decompress(fileBytes, packInfo.uncompressedSizeBytes.toInt())
            } catch (e: Exception) {
                throw PackException.IntegrityException("Decompression failed. Binary might be corrupt.")
            }

            // 9. Parse & Validate
            val response: KcpsPayload = try {
                val jsonString = String(decompressedBytes, Charsets.UTF_8)
                json.decodeFromString(jsonString)
            } catch (e: Exception) {
                throw PackException.SchemaException("Failed to parse decompressed JSON payload.")
            }

            if (response.schemaVersion > 1) {
                throw PackException.SchemaException("Payload schema version ${response.schemaVersion} too new for this client.")
            }

            // 10. Resolve relative asset paths against this pack's origin CDN and remember SKU provenance
            resolvePayloadAssetUrls(response, originBaseUrl)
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
        val cachedBase = productBaseUrlByProductId[productId]
        val orderedBases = if (cachedBase != null) {
            listOf(cachedBase)
        } else {
            val primary = inferCdnBaseUrlForProductId(productId)
            listOf(primary) + CDN_ENDPOINTS.map(::normalizeBaseUrl).filter { it != primary }
        }

        var lastError: Throwable? = null
        for (baseUrl in orderedBases) {
            try {
                val notes = apiService.getProductNotesRaw("${baseUrl}notes/$productId.notes.json")
                productBaseUrlByProductId[productId] = baseUrl
                return@withContext Result.success(notes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
            }
        }

        Result.failure(lastError ?: IOException("Editorial notes not found for $productId"))
    }

    private fun normalizeBaseUrl(baseUrl: String): String =
        if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    internal fun resolveUrlAgainstBase(rawUrl: String?, baseUrl: String): String? {
        if (rawUrl.isNullOrBlank()) return rawUrl
        val normalizedBase = normalizeBaseUrl(baseUrl)
        val trimmed = rawUrl.trim()

        if (trimmed.startsWith(LEGACY_CDN_DIST_PREFIX)) {
            return normalizedBase + trimmed.removePrefix(LEGACY_CDN_DIST_PREFIX).trimStart('/')
        }
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed
        }
        return normalizedBase + trimmed.trimStart('/')
    }

    private fun resolvePackUrls(pack: PackInfo, cdnBaseUrl: String): PackInfo {
        return pack.copy(
            endpoint = resolveUrlAgainstBase(pack.endpoint, cdnBaseUrl) ?: pack.endpoint,
            heroImageUrl = resolveUrlAgainstBase(pack.heroImageUrl, cdnBaseUrl)
        )
    }

    private fun resolvePayloadAssetUrls(payload: KcpsPayload, cdnBaseUrl: String): KcpsPayload {
        return payload.copy(
            cosmetics = payload.cosmetics.map { item ->
                productBaseUrlByProductId[item.id] = cdnBaseUrl
                item.copy(
                    imageUrl = resolveUrlAgainstBase(item.imageUrl, cdnBaseUrl) ?: item.imageUrl,
                    thumbnailUrl = resolveUrlAgainstBase(item.thumbnailUrl, cdnBaseUrl) ?: item.thumbnailUrl
                )
            },
            clothing = payload.clothing.map { item ->
                productBaseUrlByProductId[item.id] = cdnBaseUrl
                item.copy(
                    imageUrl = resolveUrlAgainstBase(item.imageUrl, cdnBaseUrl) ?: item.imageUrl,
                    thumbnailUrl = resolveUrlAgainstBase(item.thumbnailUrl, cdnBaseUrl) ?: item.thumbnailUrl
                )
            }
        )
    }

    private fun resolvePackBaseUrl(packInfo: PackInfo): String {
        packBaseUrlByPackId[packInfo.id]?.let { return it }

        val endpointUrl = packInfo.endpoint.toHttpUrlOrNull()
        if (endpointUrl != null) {
            val path = endpointUrl.encodedPath
            val dirPath = path.substringBeforeLast('/', "") + "/"
            return "${endpointUrl.scheme}://${endpointUrl.host}$dirPath"
        }

        return inferCdnBaseUrlForPack(packInfo)
    }

    private fun inferCdnBaseUrlForPack(packInfo: PackInfo): String {
        if (CatalogBrand.isZoeNudePack(packInfo)) {
            return ZOENUDE_CDN_ENDPOINT
        }
        if (packInfo.id.contains(".fashion.", ignoreCase = true)) {
            return FASHION_CDN_ENDPOINT
        }
        return COSMETICS_CDN_ENDPOINT
    }

    private fun inferTrustedKeyIdForPack(packInfo: PackInfo): String {
        if (CatalogBrand.isZoeNudePack(packInfo)) {
            return SecurityConstants.ZOENUDE_TRUSTED_KEY_ID
        }
        if (packInfo.id.contains(".fashion.", ignoreCase = true)) {
            return SecurityConstants.KOCOLOR_FASHION_TRUSTED_KEY_ID
        }
        return SecurityConstants.KOCOLOR_COSMETICS_TRUSTED_KEY_ID
    }

    private fun inferCdnBaseUrlForProductId(productId: String): String {
        val normalized = productId.lowercase()
        if (normalized.startsWith("zn-")) {
            return ZOENUDE_CDN_ENDPOINT
        }
        if (FASHION_SKU_PREFIXES.any { normalized.startsWith(it) }) {
            return FASHION_CDN_ENDPOINT
        }
        return COSMETICS_CDN_ENDPOINT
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
            if (url.isBlank() || !url.startsWith("https://")) return@forEach
            val parsed = url.toHttpUrlOrNull() ?: return@forEach
            if (parsed.host !in TRUSTED_CDN_HOSTS) return@forEach

            val request = Request.Builder()
                .url(parsed)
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
