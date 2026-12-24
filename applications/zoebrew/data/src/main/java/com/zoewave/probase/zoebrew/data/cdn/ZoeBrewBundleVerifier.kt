package com.zoewave.probase.zoebrew.data.cdn

import com.github.luben.zstd.ZstdInputStream
import com.google.crypto.tink.subtle.Ed25519Verify
import com.zoewave.probase.zoebrew.model.SignedPayloadEnvelope
import com.zoewave.probase.zoebrew.model.ZoeBrewCatalogBundle
import com.zoewave.probase.zoebrew.model.ZoeBrewPackInfo
import com.zoewave.probase.zoebrew.model.ZoeBrewPackManifest
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ZoeBrewCdnVerificationException(
    message: String,
    cause: Throwable? = null
) : SecurityException(message, cause)

/**
 * Verify-before-decompress cryptographic gate for ZoeBrew CDN `.kpkg` catalogs,
 * matching KoColor's `StarterPackRepository` + `KoColorEd25519Verifier` and GotMind's `LearnBundleVerifier`:
 * 1. Pinned `key_id` keyring lookup.
 * 2. Exact raw JSON `data` extraction & Ed25519 manifest envelope signature verification.
 * 3. Size cap & constant-time SHA-256 verification over raw `.kpkg` compressed bytes BEFORE signature or decompression.
 * 4. Ed25519 signature verification over raw `.kpkg` compressed bytes BEFORE Zstd decompression.
 * 5. Zstd magic header check & bounded streaming decompression against decompression bombs.
 */
@Singleton
class ZoeBrewBundleVerifier(
    private val trustedKeysHex: Map<String, String>,
    private val maxCompressedBytes: Long = ZoeBrewSecurityConstants.MAX_COMPRESSED_PACKAGE_BYTES,
    private val maxDecompressedBytes: Long = ZoeBrewSecurityConstants.MAX_DECOMPRESSED_PACKAGE_BYTES
) {
    @Inject
    constructor() : this(trustedKeysHex = ZoeBrewSecurityConstants.TRUSTED_KEYS)

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun verifyAndDecodeManifest(rawJson: String): SignedPayloadEnvelope<ZoeBrewPackManifest> {
        val envelope: SignedPayloadEnvelope<JsonElement> = try {
            json.decodeFromString(rawJson)
        } catch (e: Exception) {
            throw ZoeBrewCdnVerificationException("Malformed CDN manifest envelope JSON", e)
        }

        val keyId = envelope.data.jsonObject["key_id"]?.jsonPrimitive?.contentOrNull
            ?: throw ZoeBrewCdnVerificationException("Manifest missing key_id")
        val publicKeyHex = trustedKeysHex[keyId]
            ?: throw ZoeBrewCdnVerificationException("Untrusted CDN signing key_id '$keyId'")

        val exactDataJson = extractExactDataObject(rawJson)
        verifyEd25519Hex(
            publicKeyHex = publicKeyHex,
            signatureHex = envelope.signature,
            payloadBytes = exactDataJson.toByteArray(Charsets.UTF_8),
            contextLabel = "manifest($keyId)"
        )

        val manifest: ZoeBrewPackManifest = json.decodeFromJsonElement(envelope.data)
        return SignedPayloadEnvelope(
            data = manifest,
            signature = envelope.signature,
            packageVersion = envelope.packageVersion,
            schemaVersion = envelope.schemaVersion
        )
    }

    fun verifyAndDecodePackage(
        packInfo: ZoeBrewPackInfo,
        keyId: String,
        compressedBytes: ByteArray
    ): ZoeBrewCatalogBundle {
        if (packInfo.schemaVersion != ZoeBrewSecurityConstants.SUPPORTED_SCHEMA_VERSION) {
            throw ZoeBrewCdnVerificationException("Unsupported pack schemaVersion=${packInfo.schemaVersion}")
        }
        val publicKeyHex = trustedKeysHex[keyId]
            ?: throw ZoeBrewCdnVerificationException("Untrusted keyId '$keyId' for pack ${packInfo.id}")

        if (compressedBytes.isEmpty() || compressedBytes.size.toLong() > maxCompressedBytes) {
            throw ZoeBrewCdnVerificationException(
                "Compressed .kpkg size ${compressedBytes.size} outside allowed 1..$maxCompressedBytes"
            )
        }
        if (packInfo.compressedSizeBytes != compressedBytes.size.toLong()) {
            throw ZoeBrewCdnVerificationException(
                "Compressed byte size mismatch: manifest=${packInfo.compressedSizeBytes}, actual=${compressedBytes.size}"
            )
        }
        if (packInfo.uncompressedSizeBytes <= 0L || packInfo.uncompressedSizeBytes > maxDecompressedBytes) {
            throw ZoeBrewCdnVerificationException(
                "Declared uncompressedSizeBytes=${packInfo.uncompressedSizeBytes} outside 1..$maxDecompressedBytes"
            )
        }

        // 1. Constant-time SHA-256 check BEFORE Ed25519 or Zstd decompression
        val expectedSha = decodeHexStrict(packInfo.sha256, expectedByteCount = 32, label = "sha256")
        val actualSha = MessageDigest.getInstance("SHA-256").digest(compressedBytes)
        if (!MessageDigest.isEqual(actualSha, expectedSha)) {
            throw ZoeBrewCdnVerificationException("SHA-256 mismatch for .kpkg ${packInfo.id}")
        }

        // 2. Ed25519 signature verification BEFORE Zstd decompression
        verifyEd25519Hex(
            publicKeyHex = publicKeyHex,
            signatureHex = packInfo.signature,
            payloadBytes = compressedBytes,
            contextLabel = "pack(${packInfo.id})"
        )

        // 3. Zstd magic header check & bounded streaming decompression
        val magic = ZoeBrewSecurityConstants.ZSTD_MAGIC_HEADER
        if (compressedBytes.size < magic.size ||
            !compressedBytes.copyOfRange(0, magic.size).contentEquals(magic)
        ) {
            throw ZoeBrewCdnVerificationException("Invalid Zstd magic header on .kpkg ${packInfo.id}")
        }

        val decompressedBytes = decompressBoundedZstd(
            compressedBytes = compressedBytes,
            expectedUncompressedBytes = packInfo.uncompressedSizeBytes
        )

        return try {
            json.decodeFromString(
                ZoeBrewCatalogBundle.serializer(),
                decompressedBytes.toString(Charsets.UTF_8)
            )
        } catch (e: Exception) {
            throw ZoeBrewCdnVerificationException("Failed to decode ZoeBrewCatalogBundle JSON", e)
        }
    }

    private fun verifyEd25519Hex(
        publicKeyHex: String,
        signatureHex: String,
        payloadBytes: ByteArray,
        contextLabel: String
    ) {
        val pubBytes = decodeHexStrict(publicKeyHex, expectedByteCount = 32, label = "publicKey")
        val sigBytes = decodeHexStrict(signatureHex, expectedByteCount = 64, label = "signature")
        try {
            Ed25519Verify(pubBytes).verify(sigBytes, payloadBytes)
        } catch (e: GeneralSecurityException) {
            throw ZoeBrewCdnVerificationException("Ed25519 signature verification failed for $contextLabel", e)
        }
    }

    private fun decompressBoundedZstd(
        compressedBytes: ByteArray,
        expectedUncompressedBytes: Long
    ): ByteArray {
        val out = ByteArrayOutputStream(expectedUncompressedBytes.toInt().coerceAtMost(256 * 1024))
        val buffer = ByteArray(8192)
        var totalRead = 0L

        ZstdInputStream(ByteArrayInputStream(compressedBytes)).use { zstdIn ->
            while (true) {
                val read = zstdIn.read(buffer)
                if (read == -1) break
                totalRead += read
                if (totalRead > maxDecompressedBytes || totalRead > expectedUncompressedBytes) {
                    throw ZoeBrewCdnVerificationException(
                        "Decompressed size $totalRead exceeded declared bound $expectedUncompressedBytes"
                    )
                }
                out.write(buffer, 0, read)
            }
        }

        if (totalRead != expectedUncompressedBytes) {
            throw ZoeBrewCdnVerificationException(
                "Decompressed byte count mismatch: expected=$expectedUncompressedBytes, actual=$totalRead"
            )
        }
        return out.toByteArray()
    }

    internal fun extractExactDataObject(rawJson: String): String {
        val keyMatch = Regex("\"data\"\\s*:\\s*\\{").find(rawJson)
            ?: throw ZoeBrewCdnVerificationException("Envelope missing 'data' JSON object")
        val startBrace = rawJson.indexOf('{', keyMatch.range.first)
        var depth = 0
        var inString = false
        var escaped = false

        for (i in startBrace until rawJson.length) {
            val ch = rawJson[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        return rawJson.substring(startBrace, i + 1)
                    }
                }
            }
        }
        throw ZoeBrewCdnVerificationException("Unterminated 'data' JSON object in envelope")
    }

    private fun decodeHexStrict(hex: String, expectedByteCount: Int, label: String): ByteArray {
        if (hex.length != expectedByteCount * 2) {
            throw ZoeBrewCdnVerificationException(
                "Invalid $label hex length ${hex.length}, expected ${expectedByteCount * 2}"
            )
        }
        return ByteArray(expectedByteCount) { idx ->
            hex.substring(idx * 2, idx * 2 + 2).toIntOrNull(16)?.toByte()
                ?: throw ZoeBrewCdnVerificationException("Invalid hex characters in $label")
        }
    }
}
