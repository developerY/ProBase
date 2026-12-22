package com.zoewave.probase.gotmind.data.cdn

import com.github.luben.zstd.ZstdInputStream
import com.google.crypto.tink.subtle.Ed25519Verify
import com.zoewave.probase.gotmind.model.learn.LearnBundleManifest
import com.zoewave.probase.gotmind.model.learn.LearnCanonicalBundle
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

class LearnBundleVerificationException(
    message: String,
    cause: Throwable? = null
) : SecurityException(message, cause)

@Singleton
class LearnBundleVerifier(
    private val trustedPublicKeys: Map<String, String>,
    private val maxCompressedBytes: Long,
    private val maxDecompressedBytes: Long
) {
    @Inject
    constructor() : this(
        trustedPublicKeys = LearnSecurityConstants.PINNED_PUBLIC_KEYS,
        maxCompressedBytes = LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES,
        maxDecompressedBytes = LearnSecurityConstants.MAX_BUNDLE_DECOMPRESSED_BYTES
    )

    private val json = Json {
        ignoreUnknownKeys = true
    }

    /**
     * Verifies and decodes a compressed `.zst` Learn bundle strictly in cryptographic order:
     * 1. Schema version, keyId lookup against pinned Ed25519 keys, and size bounds check.
     * 2. Constant-time SHA-256 verification of raw `.zst` bytes BEFORE signature or decompression.
     * 3. Ed25519 signature verification over raw `.zst` bytes BEFORE decompression.
     * 4. Bounded Zstd stream decompression enforcing [maxDecompressedBytes] against bombs.
     * 5. Canonical JSON deserialization and bundleVersion consistency verification.
     */
    fun verifyAndDecode(
        manifest: LearnBundleManifest,
        compressedBytes: ByteArray
    ): LearnCanonicalBundle {
        if (manifest.schemaVersion != LearnSecurityConstants.SUPPORTED_SCHEMA_VERSION) {
            throw LearnBundleVerificationException(
                "Unsupported manifest schemaVersion=${manifest.schemaVersion}"
            )
        }
        if (manifest.bundleVersion <= 0) {
            throw LearnBundleVerificationException(
                "Invalid manifest bundleVersion=${manifest.bundleVersion}"
            )
        }

        val pinnedPublicKeyB64 = trustedPublicKeys[manifest.keyId]
            ?: throw LearnBundleVerificationException(
                "Untrusted signing keyId='${manifest.keyId}'"
            )

        if (compressedBytes.isEmpty() || compressedBytes.size.toLong() > maxCompressedBytes) {
            throw LearnBundleVerificationException(
                "Compressed payload size ${compressedBytes.size} is outside 1..$maxCompressedBytes"
            )
        }
        if (manifest.compressedBytes != compressedBytes.size.toLong()) {
            throw LearnBundleVerificationException(
                "Compressed byte count mismatch: manifest=${manifest.compressedBytes}, actual=${compressedBytes.size}"
            )
        }
        if (manifest.uncompressedBytes <= 0L || manifest.uncompressedBytes > maxDecompressedBytes) {
            throw LearnBundleVerificationException(
                "Declared uncompressedBytes=${manifest.uncompressedBytes} exceeds allowed range 1..$maxDecompressedBytes"
            )
        }

        // Step 2: Constant-time SHA-256 verification over raw compressed bytes BEFORE Ed25519 or Zstd
        val expectedSha256 = decodeSha256Hex(manifest.sha256)
        val computedSha256 = MessageDigest.getInstance("SHA-256").digest(compressedBytes)
        if (!MessageDigest.isEqual(computedSha256, expectedSha256)) {
            throw LearnBundleVerificationException(
                "SHA-256 digest mismatch for bundleVersion=${manifest.bundleVersion}"
            )
        }

        // Step 3: Ed25519 signature verification over raw compressed bytes BEFORE Zstd decompression
        val publicKeyBytes = decodeBase64Strict(pinnedPublicKeyB64, expectedSize = ED25519_PUBLIC_KEY_BYTES, label = "publicKey")
        val signatureBytes = decodeBase64Strict(manifest.signature, expectedSize = ED25519_SIGNATURE_BYTES, label = "signature")
        try {
            Ed25519Verify(publicKeyBytes).verify(signatureBytes, compressedBytes)
        } catch (e: GeneralSecurityException) {
            throw LearnBundleVerificationException(
                "Ed25519 signature verification failed for keyId='${manifest.keyId}'",
                e
            )
        }

        // Step 4: Bounded Zstd decompression (prevents decompression bombs even if header is forged)
        verifyZstdMagicHeader(compressedBytes)
        val decompressedBytes = decompressBounded(
            compressedBytes = compressedBytes,
            expectedUncompressedBytes = manifest.uncompressedBytes
        )

        // Step 5: Canonical JSON parse + structural sanity check
        val bundle = try {
            json.decodeFromString(
                LearnCanonicalBundle.serializer(),
                decompressedBytes.toString(Charsets.UTF_8)
            )
        } catch (e: Exception) {
            throw LearnBundleVerificationException("Failed to parse canonical Learn JSON bundle", e)
        }

        if (bundle.schemaVersion != LearnSecurityConstants.SUPPORTED_SCHEMA_VERSION) {
            throw LearnBundleVerificationException(
                "Unsupported payload schemaVersion=${bundle.schemaVersion}"
            )
        }
        if (bundle.bundleVersion != manifest.bundleVersion) {
            throw LearnBundleVerificationException(
                "Bundle version mismatch: manifest=${manifest.bundleVersion}, payload=${bundle.bundleVersion}"
            )
        }
        if (bundle.lessons.isEmpty() || bundle.subjects.isEmpty()) {
            throw LearnBundleVerificationException(
                "Verified Learn bundle must contain at least 1 subject and 1 lesson"
            )
        }

        return bundle
    }

    private fun decompressBounded(
        compressedBytes: ByteArray,
        expectedUncompressedBytes: Long
    ): ByteArray {
        val initialCapacity = expectedUncompressedBytes.coerceAtMost(64L * 1024L).toInt()
        val output = ByteArrayOutputStream(initialCapacity)
        val buffer = ByteArray(DEFAULT_BUFFER_BYTES)
        var totalRead = 0L

        try {
            ZstdInputStream(ByteArrayInputStream(compressedBytes)).use { zstdIn ->
                while (true) {
                    val read = zstdIn.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > maxDecompressedBytes) {
                        throw LearnBundleVerificationException(
                            "Decompressed stream exceeded hard safety cap ($maxDecompressedBytes bytes)"
                        )
                    }
                    output.write(buffer, 0, read)
                }
            }
        } catch (e: LearnBundleVerificationException) {
            throw e
        } catch (e: Exception) {
            throw LearnBundleVerificationException("Zstd decompression failed", e)
        }

        if (totalRead != expectedUncompressedBytes) {
            throw LearnBundleVerificationException(
                "Decompressed byte size mismatch: expected=$expectedUncompressedBytes, actual=$totalRead"
            )
        }
        return output.toByteArray()
    }

    private fun verifyZstdMagicHeader(bytes: ByteArray) {
        if (
            bytes.size < 4 ||
            bytes[0] != 0x28.toByte() ||
            bytes[1] != 0xB5.toByte() ||
            bytes[2] != 0x2F.toByte() ||
            bytes[3] != 0xFD.toByte()
        ) {
            throw LearnBundleVerificationException("Invalid Zstd magic frame header")
        }
    }

    private fun decodeSha256Hex(hex: String): ByteArray {
        val trimmed = hex.trim()
        if (trimmed.length != 64) {
            throw LearnBundleVerificationException("Invalid SHA-256 hex length: ${trimmed.length}")
        }
        val out = ByteArray(32)
        for (i in 0 until 32) {
            val hi = Character.digit(trimmed[i * 2], 16)
            val lo = Character.digit(trimmed[i * 2 + 1], 16)
            if (hi == -1 || lo == -1) {
                throw LearnBundleVerificationException("Malformed hex character in SHA-256 digest")
            }
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun decodeBase64Strict(encoded: String, expectedSize: Int, label: String): ByteArray {
        val decoded = try {
            Base64.getDecoder().decode(encoded.trim())
        } catch (e: IllegalArgumentException) {
            throw LearnBundleVerificationException("Malformed Base64 for $label", e)
        }
        if (decoded.size != expectedSize) {
            throw LearnBundleVerificationException(
                "Invalid $label length: expected $expectedSize bytes, got ${decoded.size}"
            )
        }
        return decoded
    }

    private companion object {
        const val ED25519_PUBLIC_KEY_BYTES = 32
        const val ED25519_SIGNATURE_BYTES = 64
        const val DEFAULT_BUFFER_BYTES = 16 * 1024
    }
}
