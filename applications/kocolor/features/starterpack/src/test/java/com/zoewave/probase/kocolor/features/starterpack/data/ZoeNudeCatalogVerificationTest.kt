package com.zoewave.probase.kocolor.features.starterpack.data

import android.content.Context
import android.util.Log
import com.github.luben.zstd.Zstd
import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify
import com.zoewave.probase.core.model.ritual.Formulation
import com.zoewave.probase.core.model.ritual.MacroCategory
import com.zoewave.probase.core.model.ritual.MicroCategory
import com.zoewave.probase.core.util.HashUtils
import com.zoewave.probase.kocolor.features.starterpack.data.remote.KocolorApiService
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ClothingItemDto
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.CosmeticItemDto
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.KcpsPayload
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackInfo
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.PackManifest
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ProductEditorialNotes
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepository
import com.zoewave.probase.kocolor.features.starterpack.di.StarterPackModule
import com.zoewave.probase.kocolor.features.starterpack.domain.security.KoColorEd25519Verifier
import com.zoewave.probase.kocolor.features.starterpack.domain.security.SignatureVerifier
import com.zoewave.probase.kocolor.features.starterpack.ui.MainDispatcherRule
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackEvent
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Source
import okio.buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class ZoeNudeCatalogVerificationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.isLoggable(any(), any()) } returns false
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    @Test
    fun `SecurityConstants pins all three production CDN key IDs and drops burned dev key`() {
        assertTrue(SecurityConstants.TRUSTED_KEYS.containsKey("fashion-prod-01"))
        assertTrue(SecurityConstants.TRUSTED_KEYS.containsKey("cosmetics-prod-01"))
        assertTrue(SecurityConstants.TRUSTED_KEYS.containsKey("zoenude-prod-01"))
        assertFalse(
            "Burned atelier-dev-01 key must never be trusted",
            SecurityConstants.TRUSTED_KEYS.containsKey("atelier-dev-01")
        )

        val prodVerifier = KoColorEd25519Verifier()
        val samplePayload = """{"manifest_version":1}""".toByteArray(Charsets.UTF_8)
        val zeroSigHex = "00".repeat(64)

        assertFalse(prodVerifier.verifyWithKeyId(samplePayload, zeroSigHex, "", "atelier-dev-01"))
        assertFalse(prodVerifier.verifyWithKeyId(samplePayload, zeroSigHex, "", "fashion-prod-01"))
        assertFalse(prodVerifier.verifyWithKeyId(samplePayload, zeroSigHex, "", "cosmetics-prod-01"))
        assertFalse(prodVerifier.verifyWithKeyId(samplePayload, zeroSigHex, "", "zoenude-prod-01"))
    }

    @Test
    fun `hardened OkHttpClient allows all 3 production CDNs over HTTPS and rejects redirects, HTTP, and untrusted hosts`() {
        val baseClient = StarterPackModule.buildHardenedCdnHttpClient()
        assertFalse(baseClient.followRedirects)
        assertFalse(baseClient.followSslRedirects)

        // Attach a stub network-free terminal interceptor after the security interceptor
        val stubbedClient = baseClient.newBuilder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_2)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val allowedUrls = listOf(
            "https://kocolor-fashion-cdn.pages.dev/inventory/dist/manifest.json",
            "https://kocolor-cosmetics-cdn.pages.dev/inventory/dist/manifest.json",
            "https://zoenude-cdn.pages.dev/inventory/dist/manifest.json",
            "https://cdn.kocolor.com/inventory/dist/manifest.json"
        )
        allowedUrls.forEach { url ->
            stubbedClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                assertEquals("Expected HTTPS allowlisted CDN $url to succeed", 200, resp.code)
            }
        }

        val rejectedUrls = listOf(
            "http://zoenude-cdn.pages.dev/inventory/dist/manifest.json",
            "https://kocolor-cdn.pages.dev/inventory/dist/manifest.json",
            "https://untrusted-mirror.pages.dev/inventory/dist/manifest.json"
        )
        rejectedUrls.forEach { url ->
            try {
                stubbedClient.newCall(Request.Builder().url(url).build()).execute().close()
                fail("Expected $url to be rejected by hardened CDN interceptor")
            } catch (_: IOException) {
                // Expected security rejection
            }
        }
    }

    @Test
    fun `multi-CDN repository merges Fashion, Cosmetics, and Zoe Nude manifests, verifies Zstd kpkg streams, and resolves per-CDN asset and notes URLs`() = runTest {
        val kocolorKeyPair = Ed25519Sign.KeyPair.newKeyPair()
        val zoenudeKeyPair = Ed25519Sign.KeyPair.newKeyPair()

        val kocolorSigner = Ed25519Sign(kocolorKeyPair.privateKey)
        val zoenudeSigner = Ed25519Sign(zoenudeKeyPair.privateKey)

        val verifiers = mapOf(
            "fashion-prod-01" to Ed25519Verify(kocolorKeyPair.publicKey),
            "cosmetics-prod-01" to Ed25519Verify(kocolorKeyPair.publicKey),
            "zoenude-prod-01" to Ed25519Verify(zoenudeKeyPair.publicKey)
        )

        val testVerifier = object : SignatureVerifier {
            override fun verify(payloadBytes: ByteArray, signatureHex: String, expectedSha256: String): Boolean =
                verifyWithKeyId(payloadBytes, signatureHex, expectedSha256, "fashion-prod-01")

            override fun verify(source: Source, signatureHex: String): Boolean =
                verifyWithKeyId(source, signatureHex, "fashion-prod-01")

            override fun verifyWithKeyId(
                payloadBytes: ByteArray,
                signatureHex: String,
                expectedSha256: String,
                keyId: String
            ): Boolean {
                if (expectedSha256.isNotEmpty() && !HashUtils.calculateSha256(payloadBytes).equals(expectedSha256, true)) {
                    return false
                }
                val v = verifiers[keyId] ?: return false
                return runCatching { v.verify(signatureHex.hexToBytes(), payloadBytes) }.isSuccess
            }

            override fun verifyWithKeyId(source: Source, signatureHex: String, keyId: String): Boolean {
                val v = verifiers[keyId] ?: return false
                val bytes = source.buffer().readByteArray()
                return runCatching { v.verify(signatureHex.hexToBytes(), bytes) }.isSuccess
            }
        }

        // Build Zstd-compressed, Ed25519-signed .kpkg payloads for Fashion, Cosmetics, and Zoe Nude
        val fashionPayload = KcpsPayload(
            schemaVersion = 1,
            cosmetics = emptyList(),
            clothing = listOf(
                ClothingItemDto(
                    id = "kc-shirts-301",
                    name = "Atelier Silk Shirt",
                    brand = "KoColor",
                    macroCategory = "TOPS",
                    microCategory = "SHIRT",
                    colorHex = "#F5EDE2",
                    shadeName = "Ivory Silk",
                    imageUrl = "assets/hero/kc-shirts-301.webp",
                    thumbnailUrl = "assets/thumb/kc-shirts-301_thumb.webp",
                    price = 180.0,
                    notes = "Tailored mulberry silk shirt",
                    formality = "CASUAL",
                    material = "100% Mulberry Silk"
                )
            )
        )
        val cosmeticsPayload = KcpsPayload(
            schemaVersion = 1,
            cosmetics = listOf(
                CosmeticItemDto(
                    id = "kc-lip-101",
                    name = "Velvet Lip Veil",
                    brand = "KoColor",
                    macroCategory = "LIPS",
                    microCategory = "LIPSTICK",
                    colorHex = "#B54A4A",
                    shadeName = "Atelier Rose",
                    imageUrl = "assets/hero/kc-lip-101.webp",
                    thumbnailUrl = "assets/thumb/kc-lip-101_thumb.webp",
                    price = 34.0,
                    notes = "Soft-matte lip pigment",
                    formulation = "CREAM",
                    chemistryBase = null,
                    finish = null,
                    coverage = null,
                    temperature = null,
                    volume = "3.5g",
                    paoMonths = 18,
                    expiryDate = null,
                    instructions = null,
                    ingredients = listOf("Ricinus Communis Seed Oil"),
                    allergens = emptyList(),
                    isVegan = true,
                    isCrueltyFree = true,
                    fdaDataVerified = true
                )
            ),
            clothing = emptyList()
        )
        val zoenudePayload = KcpsPayload(
            schemaVersion = 1,
            cosmetics = listOf(
                CosmeticItemDto(
                    id = "zn-cmp-104",
                    name = "Second-Skin Botanical Serum Tint",
                    brand = "Zoe Nude Cosmetics",
                    macroCategory = "COMPLEXION",
                    microCategory = "FOUNDATION",
                    colorHex = "#D8B08C",
                    shadeName = "Nude 104",
                    imageUrl = "assets/hero/zn-cmp-104.webp",
                    thumbnailUrl = "assets/thumb/zn-cmp-104_thumb.webp",
                    price = 42.0,
                    notes = "Clean botanical pigment in Moso bamboo vessel",
                    formulation = "LIQUID",
                    chemistryBase = null,
                    finish = null,
                    coverage = null,
                    temperature = null,
                    volume = "30ml",
                    paoMonths = 12,
                    expiryDate = null,
                    instructions = "Shake well and press 2-3 drops into skin.",
                    ingredients = listOf("Squalane", "Simmondsia Chinensis Seed Oil"),
                    allergens = emptyList(),
                    isVegan = true,
                    isCrueltyFree = true,
                    fdaDataVerified = true,
                    blurhash = "L6PZfSi_.AyE_3t7t7R**0o#DgR4",
                    cielab = listOf(74.2f, 8.1f, 21.4f)
                )
            ),
            clothing = emptyList()
        )

        val (fashionKpkg, fashionPack) = sealTestPack(
            packId = "com.kocolor.pack.fashion.complete",
            name = "Complete Fashion Vault",
            publisher = "KoColor",
            heroRelativePath = "assets/thumb/kc-shirts-301_thumb.webp",
            payload = fashionPayload,
            signer = kocolorSigner
        )
        val (cosmeticsKpkg, cosmeticsPack) = sealTestPack(
            packId = "com.kocolor.pack.cosmetics.complete",
            name = "Complete Cosmetics Vault",
            publisher = "KoColor",
            heroRelativePath = "assets/thumb/kc-lip-101_thumb.webp",
            payload = cosmeticsPayload,
            signer = kocolorSigner
        )
        val (zoenudeKpkg, zoenudePack) = sealTestPack(
            packId = "com.zoenude.pack.cosmetics.complete",
            name = "Zoe Nude Complete Collection",
            publisher = "Zoe Nude Cosmetics",
            heroRelativePath = "assets/hero/zn-cmp-104.webp",
            payload = zoenudePayload,
            signer = zoenudeSigner
        )

        val fashionManifestRaw = signManifestEnvelope("fashion-prod-01", listOf(fashionPack), kocolorSigner)
        val cosmeticsManifestRaw = signManifestEnvelope("cosmetics-prod-01", listOf(cosmeticsPack), kocolorSigner)
        val zoenudeManifestRaw = signManifestEnvelope("zoenude-prod-01", listOf(zoenudePack), zoenudeSigner)

        val apiService = mockk<KocolorApiService>()
        coEvery { apiService.getManifestRaw("${StarterPackRepository.FASHION_CDN_ENDPOINT}manifest.json") } answers {
            fashionManifestRaw.toResponseBody("application/json".toMediaType())
        }
        coEvery { apiService.getManifestRaw("${StarterPackRepository.COSMETICS_CDN_ENDPOINT}manifest.json") } answers {
            cosmeticsManifestRaw.toResponseBody("application/json".toMediaType())
        }
        coEvery { apiService.getManifestRaw("${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}manifest.json") } answers {
            zoenudeManifestRaw.toResponseBody("application/json".toMediaType())
        }

        val expectedZoeKpkgUrl = "${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}${zoenudePack.endpoint}"
        val expectedFashionKpkgUrl = "${StarterPackRepository.FASHION_CDN_ENDPOINT}${fashionPack.endpoint}"
        val expectedCosmeticsKpkgUrl = "${StarterPackRepository.COSMETICS_CDN_ENDPOINT}${cosmeticsPack.endpoint}"

        coEvery { apiService.downloadPackageBinary(expectedZoeKpkgUrl) } answers {
            zoenudeKpkg.toResponseBody("application/octet-stream".toMediaType())
        }
        coEvery { apiService.downloadPackageBinary(expectedFashionKpkgUrl) } answers {
            fashionKpkg.toResponseBody("application/octet-stream".toMediaType())
        }
        coEvery { apiService.downloadPackageBinary(expectedCosmeticsKpkgUrl) } answers {
            cosmeticsKpkg.toResponseBody("application/octet-stream".toMediaType())
        }

        coEvery {
            apiService.getProductNotesRaw("${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}notes/zn-cmp-104.notes.json")
        } returns ProductEditorialNotes(id = "zn-cmp-104", editorialTitle = "Zoe Nude Serum Tint")
        coEvery {
            apiService.getProductNotesRaw("${StarterPackRepository.FASHION_CDN_ENDPOINT}notes/kc-shirts-301.notes.json")
        } returns ProductEditorialNotes(id = "kc-shirts-301", editorialTitle = "Atelier Silk Shirt")
        coEvery {
            apiService.getProductNotesRaw("${StarterPackRepository.COSMETICS_CDN_ENDPOINT}notes/kc-lip-101.notes.json")
        } returns ProductEditorialNotes(id = "kc-lip-101", editorialTitle = "Velvet Lip Veil")

        val tempCacheDir = Files.createTempDirectory("multi-cdn-test").toFile()
        try {
            val context = mockk<Context>(relaxed = true)
            every { context.cacheDir } returns tempCacheDir

            val repo = StarterPackRepository(
                apiService = apiService,
                verifier = testVerifier,
                json = json,
                context = context,
                httpClient = StarterPackModule.buildHardenedCdnHttpClient()
            )

            // 1. Verify merged multi-CDN manifest & per-CDN heroImageUrl + .kpkg endpoint resolution
            val mergedManifest = repo.getManifest().data
            assertEquals(3, mergedManifest.packs.size)

            val resolvedFashion = mergedManifest.packs.first { it.id == "com.kocolor.pack.fashion.complete" }
            val resolvedCosmetics = mergedManifest.packs.first { it.id == "com.kocolor.pack.cosmetics.complete" }
            val resolvedZoeNude = mergedManifest.packs.first { it.id == "com.zoenude.pack.cosmetics.complete" }

            assertEquals(expectedFashionKpkgUrl, resolvedFashion.endpoint)
            assertEquals(
                "${StarterPackRepository.FASHION_CDN_ENDPOINT}assets/thumb/kc-shirts-301_thumb.webp",
                resolvedFashion.heroImageUrl
            )

            assertEquals(expectedCosmeticsKpkgUrl, resolvedCosmetics.endpoint)
            assertEquals(
                "${StarterPackRepository.COSMETICS_CDN_ENDPOINT}assets/thumb/kc-lip-101_thumb.webp",
                resolvedCosmetics.heroImageUrl
            )

            assertEquals(expectedZoeKpkgUrl, resolvedZoeNude.endpoint)
            assertEquals(
                "${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}assets/hero/zn-cmp-104.webp",
                resolvedZoeNude.heroImageUrl
            )

            // 2. Verify streaming SHA-256 + Ed25519 + Zstd decompression & relative payload URL resolution per CDN
            val unpackedZoe = repo.fetchVerifiedPackage(resolvedZoeNude)
            assertEquals(1, unpackedZoe.cosmetics.size)
            assertEquals(
                "${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}assets/hero/zn-cmp-104.webp",
                unpackedZoe.cosmetics.single().imageUrl
            )
            assertEquals(
                "${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}assets/thumb/zn-cmp-104_thumb.webp",
                unpackedZoe.cosmetics.single().thumbnailUrl
            )

            val (zoeDomainCosmetics, _) = repo.mapToDomainItems(unpackedZoe, resolvedZoeNude)
            val zoeItem = zoeDomainCosmetics.single()
            assertEquals("Zoe Nude Cosmetics", zoeItem.brand)
            assertEquals(Formulation.LIQUID, zoeItem.formulation)
            assertEquals(MacroCategory.COMPLEXION, zoeItem.macroCategory)
            assertEquals(MicroCategory.FOUNDATION, zoeItem.microCategory)
            assertNotNull(zoeItem.blurhash)
            assertNotNull(zoeItem.calculatedCielabL)

            val unpackedFashion = repo.fetchVerifiedPackage(resolvedFashion)
            assertEquals(
                "${StarterPackRepository.FASHION_CDN_ENDPOINT}assets/hero/kc-shirts-301.webp",
                unpackedFashion.clothing.single().imageUrl
            )

            val unpackedCosmetics = repo.fetchVerifiedPackage(resolvedCosmetics)
            assertEquals(
                "${StarterPackRepository.COSMETICS_CDN_ENDPOINT}assets/hero/kc-lip-101.webp",
                unpackedCosmetics.cosmetics.single().imageUrl
            )

            // 3. Verify editorial notes route to each product's exact origin CDN
            assertEquals("zn-cmp-104", repo.getProductEditorialNotes("zn-cmp-104").getOrThrow().id)
            assertEquals("kc-shirts-301", repo.getProductEditorialNotes("kc-shirts-301").getOrThrow().id)
            assertEquals("kc-lip-101", repo.getProductEditorialNotes("kc-lip-101").getOrThrow().id)

            coVerify(exactly = 1) {
                apiService.getProductNotesRaw("${StarterPackRepository.ZOENUDE_CDN_ENDPOINT}notes/zn-cmp-104.notes.json")
            }
            coVerify(exactly = 1) {
                apiService.getProductNotesRaw("${StarterPackRepository.FASHION_CDN_ENDPOINT}notes/kc-shirts-301.notes.json")
            }
            coVerify(exactly = 1) {
                apiService.getProductNotesRaw("${StarterPackRepository.COSMETICS_CDN_ENDPOINT}notes/kc-lip-101.notes.json")
            }
        } finally {
            tempCacheDir.deleteRecursively()
        }
    }

    @Test
    fun `CatalogBrandPreferences and StarterPackViewModel switch seamlessly between KoColor and Zoe Nude`() = runTest {
        val repository = mockk<StarterPackRepository>(relaxed = true)
        val syncRepository = mockk<PackSyncRepository>(relaxed = true)
        val brandPrefs = CatalogBrandPreferences(CatalogBrand.KOCOLOR)

        coEvery { repository.getSearchIndex() } returns emptyMap()
        every { syncRepository.getInstalledPacks() } returns flowOf(emptyList())
        every { syncRepository.ownedProductIds } returns flowOf(emptySet())
        coEvery { syncRepository.fetchManifest() } returns Result.success(emptyList())

        val vm = StarterPackViewModel(repository, syncRepository, brandPrefs)
        backgroundScope.launch { vm.uiState.collect() }
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(CatalogBrand.KOCOLOR, vm.uiState.value.selectedBrand)

        vm.onEvent(StarterPackEvent.CategorySelected("LIPS"))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("LIPS", vm.uiState.value.selectedCategory)

        // Switch to Zoe Nude Cosmetics -> brand updates & category filter resets cleanly to ALL
        vm.onEvent(StarterPackEvent.BrandSelected(CatalogBrand.ZOE_NUDE))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(CatalogBrand.ZOE_NUDE, vm.uiState.value.selectedBrand)
        assertEquals(CatalogBrand.ZOE_NUDE, brandPrefs.selectedBrand.value)
        assertEquals("ALL", vm.uiState.value.selectedCategory)
    }

    private fun sealTestPack(
        packId: String,
        name: String,
        publisher: String,
        heroRelativePath: String,
        payload: KcpsPayload,
        signer: Ed25519Sign
    ): Pair<ByteArray, PackInfo> {
        val uncompressedBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val compressedBytes = Zstd.compress(uncompressedBytes, 3)
        val sha256 = HashUtils.calculateSha256(compressedBytes)
        val shortHash = sha256.take(8)
        val signatureHex = signer.sign(compressedBytes).toHex()

        val packInfo = PackInfo(
            id = packId,
            name = name,
            description = "$name test vault",
            version = 1,
            publisher = publisher,
            packType = "CORE",
            endpoint = "$packId.$shortHash.kpkg",
            itemCount = payload.cosmetics.size + payload.clothing.size,
            compressedSizeBytes = compressedBytes.size.toLong(),
            uncompressedSizeBytes = uncompressedBytes.size.toLong(),
            sha256 = sha256,
            signature = signatureHex,
            compressionAlgorithm = "zstd",
            hashAlgorithm = "sha256",
            hashEncoding = "hex",
            signatureAlgorithm = "ed25519",
            signatureEncoding = "hex",
            packageFormatVersion = 1,
            schemaVersion = 1,
            encryption = "none",
            heroImageUrl = heroRelativePath
        )
        return compressedBytes to packInfo
    }

    private fun signManifestEnvelope(
        keyId: String,
        packs: List<PackInfo>,
        signer: Ed25519Sign
    ): String {
        val manifest = PackManifest(
            manifestVersion = 1,
            generatedAt = "2026-12-22T00:00:00Z",
            compilerVersion = "0.1.0",
            keyId = keyId,
            packs = packs
        )
        val dataJson = json.encodeToString(manifest)
        val sigHex = signer.sign(dataJson.toByteArray(Charsets.UTF_8)).toHex()
        return """{"data":$dataJson,"signature":"$sigHex","package_version":"1.0.0","schema_version":1}"""
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
