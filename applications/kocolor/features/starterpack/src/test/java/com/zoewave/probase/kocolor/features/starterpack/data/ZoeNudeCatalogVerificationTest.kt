package com.zoewave.probase.kocolor.features.starterpack.data

import com.github.luben.zstd.Zstd
import com.zoewave.probase.core.model.ritual.Formulation
import com.zoewave.probase.core.model.ritual.MacroCategory
import com.zoewave.probase.core.model.ritual.MicroCategory
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.KcpsPayload
import com.zoewave.probase.kocolor.features.starterpack.data.remote.model.ProductEditorialNotes
import com.zoewave.probase.kocolor.features.starterpack.data.repository.PackSyncRepository
import com.zoewave.probase.kocolor.features.starterpack.domain.security.KoColorEd25519Verifier
import com.zoewave.probase.kocolor.features.starterpack.ui.MainDispatcherRule
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackEvent
import com.zoewave.probase.kocolor.features.starterpack.ui.StarterPackViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ZoeNudeCatalogVerificationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val verifier = KoColorEd25519Verifier()

    private fun resolveAssetsDirOrNull(): File? {
        val candidates = listOf(
            File("src/main/assets/zoenude"),
            File("applications/kocolor/features/starterpack/src/main/assets/zoenude")
        )
        return candidates.firstOrNull { File(it, "manifest.json").exists() }
    }

    @Test
    fun `bundled Zoe Nude manifest passes Ed25519 trust bootstrap and all 7 kpkg vaults verify and decompress`() {
        val assetsDir = resolveAssetsDirOrNull()
        assumeTrue(
            "Skipping local bundle binary verification: generated assets/zoenude/ are gitignored and not built on this workspace yet",
            assetsDir != null
        )
        val manifestFile = File(assetsDir!!, "manifest.json")
        assertTrue("Bundled Zoe Nude manifest.json must exist", manifestFile.exists())

        val repo = StarterPackRepository(
            apiService = mockk(relaxed = true),
            verifier = verifier,
            json = json,
            context = mockk(relaxed = true)
        )

        val rawManifest = manifestFile.readText(Charsets.UTF_8)
        val envelope = repo.verifyAndDecodeManifestEnvelope(rawManifest)
        val manifest = envelope.data

        assertEquals(SecurityConstants.ZOENUDE_TRUSTED_KEY_ID, manifest.keyId)
        assertEquals(7, manifest.packs.size)

        val completePack = manifest.packs.find { it.id == "com.zoenude.pack.cosmetics.complete" }
        assertNotNull("Complete Zoe Nude collection pack must exist", completePack)
        assertEquals(38, completePack!!.itemCount)
        assertEquals("Zoe Nude Cosmetics", completePack.publisher)

        // Verify tampered signature is rejected
        val tamperedRaw = rawManifest.replace("\"version\":1", "\"version\":2")
        val tamperedData = repo.extractDataProperty(tamperedRaw).toByteArray(Charsets.UTF_8)
        assertFalse(
            "Tampered manifest bytes must fail Ed25519 verification",
            verifier.verifyWithKeyId(tamperedData, envelope.signature, "", manifest.keyId)
        )

        // Verify every single .kpkg binary archive, its SHA-256, Ed25519 signature, Zstd payload, images, and notes
        for (pack in manifest.packs) {
            val kpkgFile = File(assetsDir, pack.endpoint)
            assertTrue("Missing .kpkg file for ${pack.id}", kpkgFile.exists())
            assertEquals(pack.compressedSizeBytes, kpkgFile.length())

            val bytes = kpkgFile.readBytes()
            assertTrue(
                "SHA-256 + Ed25519 verification failed for ${pack.id}",
                verifier.verifyWithKeyId(bytes, pack.signature, pack.sha256, manifest.keyId)
            )
            assertTrue(
                "Streaming Ed25519 verification failed for ${pack.id}",
                kpkgFile.source().use { src ->
                    verifier.verifyWithKeyId(src, pack.signature, manifest.keyId)
                }
            )

            val decompressed = Zstd.decompress(bytes, pack.uncompressedSizeBytes.toInt())
            val payload = json.decodeFromString<KcpsPayload>(String(decompressed, Charsets.UTF_8))
            assertEquals(pack.itemCount, payload.cosmetics.size)

            val (domainCosmetics, _) = repo.mapToDomainItems(payload, pack)
            assertEquals(pack.itemCount, domainCosmetics.size)

            payload.cosmetics.zip(domainCosmetics).forEach { (dto, domain) ->
                assertEquals("Zoe Nude Cosmetics", domain.brand)
                // Ensure strict enum mapping succeeded without falling back to UNKNOWN formulation
                assertNotEquals("Formulation for ${dto.id} should not be UNKNOWN", Formulation.UNKNOWN, domain.formulation)
                assertEquals(MacroCategory.valueOf(dto.macroCategory), domain.macroCategory)
                assertEquals(MicroCategory.valueOf(dto.microCategory), domain.microCategory)
                assertNotNull("BlurHash missing on ${dto.id}", domain.blurhash)
                assertNotNull("CIELAB L* missing on ${dto.id}", domain.calculatedCielabL)

                // Verify bundled hero WebP, thumb WebP, and .notes.json exist
                val heroWebp = File(assetsDir, "assets/hero/${dto.id}.webp")
                val thumbWebp = File(assetsDir, "assets/thumb/${dto.id}_thumb.webp")
                val notesFile = File(assetsDir, "notes/${dto.id}.notes.json")
                assertTrue("Missing hero WebP for ${dto.id}", heroWebp.exists())
                assertTrue("Missing thumb WebP for ${dto.id}", thumbWebp.exists())
                assertTrue("Missing editorial notes for ${dto.id}", notesFile.exists())

                val parsedNotes = json.decodeFromString<ProductEditorialNotes>(notesFile.readText(Charsets.UTF_8))
                assertEquals(dto.id, parsedNotes.id)
                assertTrue(parsedNotes.attributes.isNotEmpty())
            }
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
}
