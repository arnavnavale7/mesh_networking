package com.meshaid.core.crypto

import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec

/**
 * Handles all cryptographic operations for MeshAid.
 *
 * Phase 1 (MVP): ECDSA P-256 key generation + message signing/verification.
 * Phase 2 will add end-to-end encryption (X3DH + Double Ratchet or PSK via QR).
 *
 * Uses standard java.security APIs — works on all Android API levels ≥ 29
 * without any additional libraries.
 */
class CryptoManager {

    private var keyPair: KeyPair? = null

    /**
     * Generate a new ECDSA P-256 keypair.
     * Call this once on first launch and persist the result.
     */
    fun generateKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
        return generator.generateKeyPair().also { keyPair = it }
    }

    /**
     * Load a previously generated keypair.
     */
    fun loadKeyPair(pair: KeyPair) {
        keyPair = pair
    }

    /**
     * Get the current public key bytes (X.509 encoded).
     */
    fun getPublicKeyBytes(): ByteArray {
        return requireKeyPair().public.encoded
    }

    /**
     * Compute a short fingerprint of a public key for display and identification.
     * Returns the first 16 hex characters of SHA-256(pubkey_bytes).
     */
    fun fingerprint(publicKeyBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(publicKeyBytes)
        return hash.take(8).joinToString("") { "%02x".format(it) }
    }

    /**
     * Get this device's public key fingerprint.
     */
    fun getOwnFingerprint(): String = fingerprint(getPublicKeyBytes())

    /**
     * Generate a globally unique message ID.
     * id = SHA-256(sender_pubkey + timestamp_bytes + nonce)
     */
    fun generateMessageId(timestampMs: Long): String {
        val pubKey = getPublicKeyBytes()
        val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val timestampBytes = ByteArray(8).also { buf ->
            for (i in 0..7) buf[i] = (timestampMs shr (56 - i * 8) and 0xFF).toByte()
        }

        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(pubKey)
        digest.update(timestampBytes)
        digest.update(nonce)
        val hash = digest.digest()

        return hash.joinToString("") { "%02x".format(it) }
    }

    /**
     * Sign arbitrary raw bytes using our private key.
     * Used for identity handshake packets and other non-message signatures.
     */
    fun signRaw(data: ByteArray): ByteArray {
        val privateKey = requireKeyPair().private
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(privateKey)
        signer.update(data)
        return signer.sign()
    }

    /**
     * Verify a signature over arbitrary raw bytes against a public key.
     * Used for identity handshake verification.
     */
    fun verifyRaw(data: ByteArray, signature: ByteArray, publicKeyBytes: ByteArray): Boolean {
        return try {
            val publicKey = decodePublicKey(publicKeyBytes)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(data)
            verifier.verify(signature)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Sign a message. Signs over (id + type_bytes + payload).
     * This matches the spec: "signature over (id + type + payload) by sender_pubkey"
     */
    fun sign(messageId: String, messageType: Int, payload: ByteArray): ByteArray {
        val privateKey = requireKeyPair().private
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(privateKey)

        signer.update(messageId.toByteArray(Charsets.UTF_8))
        signer.update(byteArrayOf(messageType.toByte()))
        signer.update(payload)

        return signer.sign()
    }

    /**
     * Verify a message signature against the sender's public key.
     * Returns true if the signature is valid, false otherwise.
     */
    fun verify(
        messageId: String,
        messageType: Int,
        payload: ByteArray,
        signature: ByteArray,
        senderPublicKeyBytes: ByteArray
    ): Boolean {
        return try {
            val publicKey = decodePublicKey(senderPublicKeyBytes)
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)

            verifier.update(messageId.toByteArray(Charsets.UTF_8))
            verifier.update(byteArrayOf(messageType.toByte()))
            verifier.update(payload)

            verifier.verify(signature)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Decode a public key from X.509 encoded bytes.
     */
    private fun decodePublicKey(bytes: ByteArray): PublicKey {
        val keyFactory = KeyFactory.getInstance("EC")
        return keyFactory.generatePublic(X509EncodedKeySpec(bytes))
    }

    /**
     * Export the private key bytes for secure storage.
     * In production, this should be stored in Android Keystore.
     */
    fun getPrivateKeyBytes(): ByteArray = requireKeyPair().private.encoded

    /**
     * Reconstruct a keypair from stored bytes.
     */
    fun restoreKeyPair(publicKeyBytes: ByteArray, privateKeyBytes: ByteArray): KeyPair {
        val keyFactory = KeyFactory.getInstance("EC")
        val publicKey = keyFactory.generatePublic(X509EncodedKeySpec(publicKeyBytes))
        val privateKey = keyFactory.generatePrivate(
            java.security.spec.PKCS8EncodedKeySpec(privateKeyBytes)
        )
        return KeyPair(publicKey, privateKey).also { keyPair = it }
    }

    private fun requireKeyPair(): KeyPair =
        keyPair ?: throw IllegalStateException(
            "No keypair loaded. Call generateKeyPair() or restoreKeyPair() first."
        )
}
