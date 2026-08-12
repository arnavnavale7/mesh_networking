package com.meshaid.mesh.sync

import org.junit.Assert.*
import org.junit.Test

class BloomFilterTest {

    @Test
    fun testBloomFilterAddAndContains() {
        val filter = BloomFilter()
        val id1 = "msg_abc123"
        val id2 = "msg_def456"
        val id3 = "msg_ghi789"

        filter.add(id1)
        filter.add(id2)

        assertTrue(filter.mightContain(id1))
        assertTrue(filter.mightContain(id2))
        assertFalse(filter.mightContain(id3))
    }

    @Test
    fun testBloomFilterByteArraySerialization() {
        val filter = BloomFilter()
        filter.add("msg_001")
        filter.add("msg_002")

        val bytes = filter.toByteArray()
        // 12 bytes header (sizeBits, hashCount, itemCount) + 1200 bytes bit array (9600 bits) = 1212 bytes
        assertEquals(1212, bytes.size)

        val restored = BloomFilter.fromByteArray(bytes)
        assertTrue(restored.mightContain("msg_001"))
        assertTrue(restored.mightContain("msg_002"))
        assertFalse(restored.mightContain("msg_003"))
    }

    @Test
    fun testComputeMissing() {
        val filter = BloomFilter()
        filter.add("msg_1")
        filter.add("msg_2")

        val ourIds = listOf("msg_1", "msg_2", "msg_3", "msg_4")
        val missing = filter.computeMissing(ourIds)

        assertEquals(2, missing.size)
        assertTrue(missing.contains("msg_3"))
        assertTrue(missing.contains("msg_4"))
        assertFalse(missing.contains("msg_1"))
        assertFalse(missing.contains("msg_2"))
    }
}
