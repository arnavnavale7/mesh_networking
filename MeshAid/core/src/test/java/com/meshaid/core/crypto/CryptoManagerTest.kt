package com.meshaid.core.crypto

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class CryptoManagerTest {

    private lateinit var crypto: CryptoManager

    @Before
    fun setUp() {
        crypto = CryptoManager()
        crypto.generateKeyPair()
    }

    @Test
    fun testKeyPairGenerationAndFingerprint() {
        val pubKeyBytes = crypto.getPublicKeyBytes()
        assertNotNull(pubKeyBytes)
        assertTrue(pubKeyBytes.isNotEmpty())

        val fingerprint = crypto.getOwnFingerprint()
        assertNotNull(fingerprint)
        assertEquals(16, fingerprint.length) // First 8 bytes in hex = 16 chars
    }

    @Test
    fun testSigningAndVerification() {
        val now = System.currentTimeMillis()
        val messageId = crypto.generateMessageId(now)
        val messageType = 0 // CHAT
        val payload = "Hello from Phone A".toByteArray(Charsets.UTF_8)

        val signature = crypto.sign(messageId, messageType, payload)
        assertNotNull(signature)
        assertTrue(signature.isNotEmpty())

        val isValid = crypto.verify(
            messageId = messageId,
            messageType = messageType,
            payload = payload,
            signature = signature,
            senderPublicKeyBytes = crypto.getPublicKeyBytes()
        )
        assertTrue("Signature verification must succeed for legitimate message", isValid)
    }

    @Test
    fun testTamperedPayloadFailsVerification() {
        val now = System.currentTimeMillis()
        val messageId = crypto.generateMessageId(now)
        val messageType = 0
        val payload = "Original Message".toByteArray(Charsets.UTF_8)
        val signature = crypto.sign(messageId, messageType, payload)

        val tamperedPayload = "Tampered Message".toByteArray(Charsets.UTF_8)
        val isValid = crypto.verify(
            messageId = messageId,
            messageType = messageType,
            payload = tamperedPayload,
            signature = signature,
            senderPublicKeyBytes = crypto.getPublicKeyBytes()
        )
        assertFalse("Tampered payload must fail signature verification", isValid)
    }

    @Test
    fun testMessageIdGeneration() {
        val now = 1700000000000L
        val id1 = crypto.generateMessageId(now)
        val id2 = crypto.generateMessageId(now)
        assertNotEquals("Each message ID must have a unique random nonce", id1, id2)
        assertEquals(64, id1.length) // 32 bytes in hex = 64 chars
        assertEquals(64, id2.length)
    }
}
