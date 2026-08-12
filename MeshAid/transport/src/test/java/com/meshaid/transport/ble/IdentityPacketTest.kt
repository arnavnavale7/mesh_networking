package com.meshaid.transport.ble

import org.junit.Assert.*
import org.junit.Test

class IdentityPacketTest {

    @Test
    fun testIdentityPacketSerializationRoundtrip() {
        val original = IdentityPacket(
            displayName = "Alice-Pixel",
            publicKey = byteArrayOf(10, 20, 30, 40, 50, 60),
            signature = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8),
            appVersion = 1
        )

        val serialized = IdentityPacket.serialize(original)
        assertTrue(serialized.isNotEmpty())

        val deserialized = IdentityPacket.deserialize(serialized)
        assertNotNull(deserialized)
        assertEquals(original.displayName, deserialized!!.displayName)
        assertArrayEquals(original.publicKey, deserialized.publicKey)
        assertArrayEquals(original.signature, deserialized.signature)
        assertEquals(original.appVersion, deserialized.appVersion)
    }

    @Test
    fun testSignableDataMatches() {
        val signable1 = IdentityPacket.buildSignableData("Bob", byteArrayOf(1, 2, 3), 1)
        val signable2 = IdentityPacket.buildSignableData("Bob", byteArrayOf(1, 2, 3), 1)
        assertArrayEquals(signable1, signable2)

        val different = IdentityPacket.buildSignableData("Bob2", byteArrayOf(1, 2, 3), 1)
        assertFalse(signable1.contentEquals(different))
    }
}
