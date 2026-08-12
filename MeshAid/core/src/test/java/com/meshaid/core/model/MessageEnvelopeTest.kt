package com.meshaid.core.model

import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.Assert.*
import org.junit.Test

class MessageEnvelopeTest {

    @Test
    fun testEnvelopeProtobufSerializationRoundtrip() {
        val original = MessageEnvelope(
            id = "msg_1234567890abcdef",
            type = MessageType.CHAT.value,
            priority = MessagePriority.GENERAL,
            ttlHops = 3,
            createdAt = 1700000000000L,
            expiresAt = 1700086400000L,
            senderPubKey = byteArrayOf(1, 2, 3, 4, 5),
            destination = "dest_peer_fp_98765",
            signature = byteArrayOf(10, 20, 30, 40),
            payload = "Hello BLE Mesh".toByteArray(Charsets.UTF_8)
        )

        val bytes = ProtoBuf.encodeToByteArray(MessageEnvelope.serializer(), original)
        assertTrue(bytes.isNotEmpty())

        val deserialized = ProtoBuf.decodeFromByteArray(MessageEnvelope.serializer(), bytes)
        assertEquals(original.id, deserialized.id)
        assertEquals(original.type, deserialized.type)
        assertEquals(original.priority, deserialized.priority)
        assertEquals(original.ttlHops, deserialized.ttlHops)
        assertEquals(original.createdAt, deserialized.createdAt)
        assertEquals(original.expiresAt, deserialized.expiresAt)
        assertArrayEquals(original.senderPubKey, deserialized.senderPubKey)
        assertEquals(original.destination, deserialized.destination)
        assertArrayEquals(original.signature, deserialized.signature)
        assertArrayEquals(original.payload, deserialized.payload)
        assertEquals("Hello BLE Mesh", deserialized.payloadText())
    }

    @Test
    fun testTtlDecrement() {
        val original = MessageEnvelope(
            id = "test_msg",
            type = MessageType.CHAT.value,
            priority = MessagePriority.GENERAL,
            ttlHops = 3,
            createdAt = 1000L,
            expiresAt = 5000L,
            senderPubKey = byteArrayOf(),
            signature = byteArrayOf(),
            payload = byteArrayOf()
        )

        val hop1 = original.decrementTtl()
        assertEquals(2, hop1.ttlHops)
        assertFalse(hop1.isHopExhausted())

        val hop2 = hop1.decrementTtl()
        assertEquals(1, hop2.ttlHops)
        assertFalse(hop2.isHopExhausted())

        val hop3 = hop2.decrementTtl()
        assertEquals(0, hop3.ttlHops)
        assertTrue(hop3.isHopExhausted())
    }
}
