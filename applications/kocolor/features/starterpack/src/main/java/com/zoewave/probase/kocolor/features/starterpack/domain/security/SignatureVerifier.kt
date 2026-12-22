package com.zoewave.probase.kocolor.features.starterpack.domain.security

import com.google.crypto.tink.subtle.Ed25519Verify
import com.zoewave.probase.core.util.HashUtils
import com.zoewave.probase.kocolor.features.starterpack.data.SecurityConstants
import okio.Source
import okio.buffer
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

interface SignatureVerifier {
    /**
     * @param payloadBytes The exact raw JSON byte array of the 'data' field.
     * @param signatureHex The hex string signature from the envelope.
     * @param expectedSha256 The SHA-256 hash provided in the manifest. If empty, hash check is skipped.
     */
    fun verify(payloadBytes: ByteArray, signatureHex: String, expectedSha256: String): Boolean

    /**
     * Overload for streaming verification to protect the heap.
     * @param source The Okio Source containing the raw binary payload.
     * @param signatureHex The hex string signature from the manifest.
     */
    fun verify(source: Source, signatureHex: String): Boolean

    /**
     * Keyring-aware verification against a specific pinned [keyId] in [SecurityConstants.TRUSTED_KEYS].
     */
    fun verifyWithKeyId(
        payloadBytes: ByteArray,
        signatureHex: String,
        expectedSha256: String,
        keyId: String
    ): Boolean = verify(payloadBytes, signatureHex, expectedSha256)

    /**
     * Keyring-aware streaming verification against a specific pinned [keyId] in [SecurityConstants.TRUSTED_KEYS].
     */
    fun verifyWithKeyId(
        source: Source,
        signatureHex: String,
        keyId: String
    ): Boolean = verify(source, signatureHex)
}

@Singleton
class KoColorEd25519Verifier @Inject constructor() : SignatureVerifier {

    private val verifiersByKeyId = ConcurrentHashMap<String, Ed25519Verify>()

    private fun verifierFor(keyId: String): Ed25519Verify? {
        val publicKeyHex = SecurityConstants.TRUSTED_KEYS[keyId] ?: return null
        return verifiersByKeyId.getOrPut(keyId) {
            Ed25519Verify(publicKeyHex.decodeHex())
        }
    }

    override fun verify(payloadBytes: ByteArray, signatureHex: String, expectedSha256: String): Boolean {
        return verifyWithKeyId(
            payloadBytes = payloadBytes,
            signatureHex = signatureHex,
            expectedSha256 = expectedSha256,
            keyId = SecurityConstants.KOCOLOR_TRUSTED_KEY_ID
        )
    }

    override fun verify(source: Source, signatureHex: String): Boolean {
        return verifyWithKeyId(
            source = source,
            signatureHex = signatureHex,
            keyId = SecurityConstants.KOCOLOR_TRUSTED_KEY_ID
        )
    }

    override fun verifyWithKeyId(
        payloadBytes: ByteArray,
        signatureHex: String,
        expectedSha256: String,
        keyId: String
    ): Boolean {
        // 1. Fast-Fail Integrity Check (SHA-256)
        if (expectedSha256.isNotEmpty()) {
            val calculatedHash = HashUtils.calculateSha256(payloadBytes)
            if (!calculatedHash.equals(expectedSha256, ignoreCase = true)) {
                return false
            }
        }

        // 2. Cryptographic Authenticity Check (Ed25519 via Tink against pinned keyring)
        val edVerifier = verifierFor(keyId) ?: return false
        return try {
            val signatureBytes = signatureHex.decodeHex()
            edVerifier.verify(signatureBytes, payloadBytes)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun verifyWithKeyId(
        source: Source,
        signatureHex: String,
        keyId: String
    ): Boolean {
        val edVerifier = verifierFor(keyId) ?: return false
        return try {
            val payloadBytes = source.buffer().readByteArray()
            val signatureBytes = signatureHex.decodeHex()
            edVerifier.verify(signatureBytes, payloadBytes)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun String.decodeHex(): ByteArray {
        check(length % 2 == 0) { "Must have an even length" }
        return chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
    }
}
