package com.meshaid.mesh.sync

import com.meshaid.core.util.Constants
import java.security.MessageDigest
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * A probabilistic data structure used to verify set membership of message IDs.
 *
 * Facilitates bandwidth-efficient message synchronization. By summarizing local message IDs into a
 * compact bit array, it allows remote peers to compute difference lists without transmitting entire
 * message lists. Includes false positive rates estimations and double-hash generation.
 */
class BloomFilter(
    /** Size of the bit array */
    val sizeBits: Int = Constants.BLOOM_FILTER_SIZE_BITS,
    /** Number of hash functions to use */
    val hashCount: Int = Constants.BLOOM_FILTER_HASH_COUNT
) {
    private val bitArray = ByteArray((sizeBits + 7) / 8)
    private var itemCount = 0

    /**
     * Add an item (message ID string) to the filter.
     */
    fun add(item: String) {
        val hashes = computeHashes(item)
        for (hash in hashes) {
            val index = abs(hash % sizeBits)
            setBit(index)
        }
        itemCount++
    }

    /**
     * Check if an item might be in the filter.
     *
     * @return true if the item is probably in the set (may be false positive),
     *         false if the item is definitely NOT in the set (no false negatives)
     */
    fun mightContain(item: String): Boolean {
        val hashes = computeHashes(item)
        for (hash in hashes) {
            val index = abs(hash % sizeBits)
            if (!getBit(index)) return false
        }
        return true
    }

    /**
     * Compute the set of items in [myIds] that are probably NOT in this filter.
     * These are the items the other device likely doesn't have.
     *
     * @param myIds The message IDs this device holds
     * @return List of IDs that are probably not in the peer's set
     */
    fun computeMissing(myIds: List<String>): List<String> {
        return myIds.filter { !mightContain(it) }
    }

    /**
     * Serialize the Bloom filter to bytes for wire transfer.
     */
    fun toByteArray(): ByteArray {
        val header = ByteBuffer.allocate(12)
            .putInt(sizeBits)
            .putInt(hashCount)
            .putInt(itemCount)
            .array()
        return header + bitArray
    }

    /**
     * Estimate the current false positive rate.
     */
    fun estimatedFalsePositiveRate(): Double {
        if (itemCount == 0) return 0.0
        val m = sizeBits.toDouble()
        val k = hashCount.toDouble()
        val n = itemCount.toDouble()
        return (1 - Math.E.pow(-k * n / m)).pow(k)
    }

    /**
     * Generate [hashCount] independent hash values for a given item.
     * Uses double-hashing technique: h_i(x) = h1(x) + i * h2(x)
     * where h1 and h2 come from SHA-256 of the item.
     */
    private fun computeHashes(item: String): IntArray {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(item.toByteArray(Charsets.UTF_8))

        // Extract two 32-bit hash values from the SHA-256 output
        val h1 = ByteBuffer.wrap(hash, 0, 4).int
        val h2 = ByteBuffer.wrap(hash, 4, 4).int

        return IntArray(hashCount) { i ->
            abs(h1 + i * h2)
        }
    }

    private fun setBit(index: Int) {
        bitArray[index / 8] = (bitArray[index / 8].toInt() or (1 shl (index % 8))).toByte()
    }

    private fun getBit(index: Int): Boolean {
        return (bitArray[index / 8].toInt() and (1 shl (index % 8))) != 0
    }

    companion object {
        /**
         * Deserialize a Bloom filter from bytes received over the wire.
         */
        fun fromByteArray(data: ByteArray): BloomFilter {
            if (data.size < 12) {
                throw IllegalArgumentException("Invalid BloomFilter data: too small")
            }
            val header = ByteBuffer.wrap(data, 0, 12)
            val sizeBits = header.getInt()
            val hashCount = header.getInt()
            val itemCount = header.getInt()

            // Validate against absurd values to prevent OOM (e.g. if we accidentally read a MessageEnvelope)
            if (sizeBits <= 0 || sizeBits > 10_000_000) {
                throw IllegalArgumentException("Invalid BloomFilter sizeBits: $sizeBits")
            }
            if (hashCount <= 0 || hashCount > 100) {
                throw IllegalArgumentException("Invalid BloomFilter hashCount: $hashCount")
            }

            val filter = BloomFilter(sizeBits, hashCount)
            val bitData = data.copyOfRange(12, data.size)
            System.arraycopy(bitData, 0, filter.bitArray, 0,
                minOf(bitData.size, filter.bitArray.size))
            filter.itemCount = itemCount

            return filter
        }

        /**
         * Calculate optimal Bloom filter size for a given expected number of items
         * and desired false positive rate.
         */
        fun optimalSize(expectedItems: Int, falsePositiveRate: Double = 0.01): Pair<Int, Int> {
            val m = (-expectedItems * ln(falsePositiveRate) / (ln(2.0).pow(2))).roundToInt()
            val k = (m.toDouble() / expectedItems * ln(2.0)).roundToInt()
            return Pair(m, k)
        }
    }
}
