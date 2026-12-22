package com.zoewave.probase.gotmind.data.cdn

import com.github.luben.zstd.Zstd
import com.google.crypto.tink.subtle.Ed25519Sign
import com.zoewave.probase.gotmind.model.learn.LearnBundleManifest
import com.zoewave.probase.gotmind.model.learn.LearnCanonicalBundle
import com.zoewave.probase.gotmind.model.learn.LearnCrossword
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClue
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClues
import com.zoewave.probase.gotmind.model.learn.LearnDailyWord
import com.zoewave.probase.gotmind.model.learn.LearnKnowledgeCheck
import com.zoewave.probase.gotmind.model.learn.LearnLessonPoint
import com.zoewave.probase.gotmind.model.learn.LearnQuizChoice
import com.zoewave.probase.gotmind.model.learn.LearnRemoteLesson
import com.zoewave.probase.gotmind.model.learn.LearnRemotePath
import com.zoewave.probase.gotmind.model.learn.LearnRemoteSubject
import java.security.MessageDigest
import java.util.Base64
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnBundleVerifierTest {

    private val json = Json { encodeDefaults = true }

    private fun sampleBundle(version: Int = 2): LearnCanonicalBundle = LearnCanonicalBundle(
        schemaVersion = 1,
        bundleVersion = version,
        generatedAt = "2026-12-21T00:00:00Z",
        dailyDiscoveryLessonId = "ocean_tides",
        allInterests = listOf("Science", "Nature", "Culture"),
        subjects = listOf(
            LearnRemoteSubject(
                id = "science",
                sortOrder = 0,
                title = "Science",
                subtitle = "Physics & cosmos",
                iconType = "science",
                containerTone = "SURFACE_VARIANT_PRIMARY",
                defaultLessonId = "ocean_tides"
            )
        ),
        paths = listOf(
            LearnRemotePath(
                id = "universe",
                sortOrder = 0,
                title = "Understanding the Universe",
                subtitle = "1. Ocean Tides",
                totalLessons = 1,
                lessonTitles = listOf("How Ocean Tides Work"),
                lessonIds = listOf("ocean_tides"),
                imagePath = "/v1/assets/img_learn_cosmos_path.8315fcef.webp",
                isFeatured = true
            )
        ),
        lessons = listOf(
            LearnRemoteLesson(
                id = "ocean_tides",
                sortOrder = 0,
                subjectId = "science",
                categoryLabel = "DAILY DISCOVERY",
                title = "How Ocean Tides Work",
                hook = "The Moon gently shapes Earth's oceans.",
                readMinutes = 2,
                imagePath = "/v1/assets/img_learn_ocean_tides.4a8813f6.webp",
                imageContentDescription = "Ocean waves at dusk",
                points = listOf(
                    LearnLessonPoint(
                        number = 1,
                        title = "Gravitational pull",
                        body = "Lunar gravity draws ocean water toward the Moon."
                    )
                ),
                knowledgeCheck = LearnKnowledgeCheck(
                    question = "Why do most coasts see two high tides daily?",
                    choices = listOf(
                        LearnQuizChoice("Gravity on the near side and inertia on the far side", true),
                        LearnQuizChoice("Solar wind pushing clouds", false)
                    ),
                    explanation = "Two tidal bulges form on opposite sides of Earth."
                ),
                zenConnectionTitle = "Listen to Ocean Waves",
                zenSoundscapeId = "ocean_waves"
            )
        ),
        dailyWords = listOf(
            LearnDailyWord(
                id = "petrichor",
                publishDate = "2026-12-21",
                word = "Petrichor",
                pronunciation = "/ˈpe.trɪ.kɔːr/",
                partOfSpeech = "noun",
                definition = "Earthy scent after rain.",
                exampleSentence = "Petrichor drifted across the stone path.",
                origin = "Greek"
            )
        ),
        crosswords = listOf(
            LearnCrossword(
                id = "cw_cosmic_01",
                title = "Cosmic Tides",
                difficulty = "Gentle",
                publishDate = "2026-12-21",
                width = 3,
                height = 3,
                solutionGrid = listOf("SEA", "ORB", "SUN"),
                clues = LearnCrosswordClues(
                    across = listOf(LearnCrosswordClue(1, 0, 0, 3, "Ocean expanse")),
                    down = listOf(LearnCrosswordClue(1, 0, 0, 3, "Distress signal letters"))
                )
            )
        )
    )

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun validSignedZstdBundleVerifiesAndDecodesCleanly() {
        val keyPair = Ed25519Sign.KeyPair.newKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.publicKey)
        val verifier = LearnBundleVerifier(
            trustedPublicKeys = mapOf(LearnSecurityConstants.TRUSTED_KEY_ID to pubB64),
            maxCompressedBytes = LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES,
            maxDecompressedBytes = LearnSecurityConstants.MAX_BUNDLE_DECOMPRESSED_BYTES
        )

        val rawJsonBytes = json.encodeToString(LearnCanonicalBundle.serializer(), sampleBundle(2))
            .toByteArray(Charsets.UTF_8)
        val compressed = Zstd.compress(rawJsonBytes, 19)
        val signature = Ed25519Sign(keyPair.privateKey).sign(compressed)

        val manifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = 2,
            keyId = LearnSecurityConstants.TRUSTED_KEY_ID,
            bundlePath = "/v1/bundles/learn-v2.abcdef123456.json.zst",
            sha256 = sha256Hex(compressed),
            signature = Base64.getEncoder().encodeToString(signature),
            uncompressedBytes = rawJsonBytes.size.toLong(),
            compressedBytes = compressed.size.toLong(),
            generatedAt = "2026-12-21T00:00:00Z"
        )

        val decoded = verifier.verifyAndDecode(manifest, compressed)
        assertEquals(2, decoded.bundleVersion)
        assertEquals("ocean_tides", decoded.dailyDiscoveryLessonId)
        assertEquals(1, decoded.lessons.size)
        assertEquals(1, decoded.dailyWords.size)
        assertEquals(1, decoded.crosswords.size)
    }

    @Test
    fun tamperedCompressedByteFailsSha256BeforeDecompression() {
        val keyPair = Ed25519Sign.KeyPair.newKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.publicKey)
        val verifier = LearnBundleVerifier(
            trustedPublicKeys = mapOf(LearnSecurityConstants.TRUSTED_KEY_ID to pubB64),
            maxCompressedBytes = LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES,
            maxDecompressedBytes = LearnSecurityConstants.MAX_BUNDLE_DECOMPRESSED_BYTES
        )

        val rawJsonBytes = json.encodeToString(LearnCanonicalBundle.serializer(), sampleBundle(2))
            .toByteArray(Charsets.UTF_8)
        val compressed = Zstd.compress(rawJsonBytes, 19)
        val signature = Ed25519Sign(keyPair.privateKey).sign(compressed)

        val manifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = 2,
            keyId = LearnSecurityConstants.TRUSTED_KEY_ID,
            bundlePath = "/v1/bundles/learn-v2.json.zst",
            sha256 = sha256Hex(compressed),
            signature = Base64.getEncoder().encodeToString(signature),
            uncompressedBytes = rawJsonBytes.size.toLong(),
            compressedBytes = compressed.size.toLong(),
            generatedAt = "2026-12-21T00:00:00Z"
        )

        val tampered = compressed.copyOf().also { bytes ->
            bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0x5A).toByte()
        }

        val error = assertThrows(LearnBundleVerificationException::class.java) {
            verifier.verifyAndDecode(manifest, tampered)
        }
        assertTrue(error.message.orEmpty().contains("SHA-256"))
    }

    @Test
    fun validSha256WithForgedEd25519SignatureFailsVerification() {
        val trustedKeyPair = Ed25519Sign.KeyPair.newKeyPair()
        val attackerKeyPair = Ed25519Sign.KeyPair.newKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(trustedKeyPair.publicKey)
        val verifier = LearnBundleVerifier(
            trustedPublicKeys = mapOf(LearnSecurityConstants.TRUSTED_KEY_ID to pubB64),
            maxCompressedBytes = LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES,
            maxDecompressedBytes = LearnSecurityConstants.MAX_BUNDLE_DECOMPRESSED_BYTES
        )

        val rawJsonBytes = json.encodeToString(LearnCanonicalBundle.serializer(), sampleBundle(3))
            .toByteArray(Charsets.UTF_8)
        val compressed = Zstd.compress(rawJsonBytes, 19)
        val forgedSignature = Ed25519Sign(attackerKeyPair.privateKey).sign(compressed)

        val manifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = 3,
            keyId = LearnSecurityConstants.TRUSTED_KEY_ID,
            bundlePath = "/v1/bundles/learn-v3.json.zst",
            sha256 = sha256Hex(compressed),
            signature = Base64.getEncoder().encodeToString(forgedSignature),
            uncompressedBytes = rawJsonBytes.size.toLong(),
            compressedBytes = compressed.size.toLong(),
            generatedAt = "2026-12-21T00:00:00Z"
        )

        val error = assertThrows(LearnBundleVerificationException::class.java) {
            verifier.verifyAndDecode(manifest, compressed)
        }
        assertTrue(error.message.orEmpty().contains("Ed25519 signature"))
    }

    @Test
    fun unknownKeyIdFailsCleanly() {
        val keyPair = Ed25519Sign.KeyPair.newKeyPair()
        val verifier = LearnBundleVerifier()
        val rawJsonBytes = json.encodeToString(LearnCanonicalBundle.serializer(), sampleBundle(1))
            .toByteArray(Charsets.UTF_8)
        val compressed = Zstd.compress(rawJsonBytes, 3)
        val sig = Ed25519Sign(keyPair.privateKey).sign(compressed)

        val manifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = 1,
            keyId = "untrusted-attacker-key-99",
            bundlePath = "/v1/bundles/learn-v1.json.zst",
            sha256 = sha256Hex(compressed),
            signature = Base64.getEncoder().encodeToString(sig),
            uncompressedBytes = rawJsonBytes.size.toLong(),
            compressedBytes = compressed.size.toLong(),
            generatedAt = "2026-12-21T00:00:00Z"
        )

        val error = assertThrows(LearnBundleVerificationException::class.java) {
            verifier.verifyAndDecode(manifest, compressed)
        }
        assertTrue(error.message.orEmpty().contains("Untrusted signing keyId"))
    }

    @Test
    fun oversizedDecompressionBombFailsMaxSizeGuard() {
        val keyPair = Ed25519Sign.KeyPair.newKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.publicKey)
        val strictMaxBytes = 4_096L
        val verifier = LearnBundleVerifier(
            trustedPublicKeys = mapOf(LearnSecurityConstants.TRUSTED_KEY_ID to pubB64),
            maxCompressedBytes = 1024L * 1024L,
            maxDecompressedBytes = strictMaxBytes
        )

        // Highly compressible 128 KiB payload compresses to < 100 bytes, simulating a zstd bomb
        val bombPayload = ByteArray(128 * 1024) { 'A'.code.toByte() }
        val compressedBomb = Zstd.compress(bombPayload, 19)
        val signature = Ed25519Sign(keyPair.privateKey).sign(compressedBomb)

        // Case A: Manifest truthfully declares > maxDecompressedBytes
        val honestBombManifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = 4,
            keyId = LearnSecurityConstants.TRUSTED_KEY_ID,
            bundlePath = "/v1/bundles/bomb.json.zst",
            sha256 = sha256Hex(compressedBomb),
            signature = Base64.getEncoder().encodeToString(signature),
            uncompressedBytes = bombPayload.size.toLong(),
            compressedBytes = compressedBomb.size.toLong(),
            generatedAt = "2026-12-21T00:00:00Z"
        )
        assertThrows(LearnBundleVerificationException::class.java) {
            verifier.verifyAndDecode(honestBombManifest, compressedBomb)
        }

        // Case B: Manifest lies about uncompressedBytes (claims 1024 bytes), stream cap still aborts!
        val lyingBombManifest = honestBombManifest.copy(uncompressedBytes = 1024L)
        val streamError = assertThrows(LearnBundleVerificationException::class.java) {
            verifier.verifyAndDecode(lyingBombManifest, compressedBomb)
        }
        assertTrue(streamError.message.orEmpty().contains("exceeded hard safety cap"))
    }
}
