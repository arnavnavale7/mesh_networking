package com.meshaid.transport.api

import kotlinx.coroutines.flow.Flow

/**
 * Represents an active bidirectional point-to-point connection with a remote peer.
 *
 * Provides a framed byte stream interface over the physical link. Length prefixes are enforced,
 * and chunking/reassembly logic is automatically handled internally to accommodate hardware MTU
 * limitations (such as BLE characteristics).
 */
interface TransportConnection {
    /** The peer this connection is established with */
    val peer: TransportPeer

    /** Maximum payload size for a single logical message (bytes) */
    val maxPayloadSize: Int

    /**
     * Estimated bandwidth in bytes/sec.
     * Used by the mesh layer to decide whether to upgrade
     * from BLE to Wi-Fi Direct for large transfers.
     */
    val estimatedBandwidthBps: Int

    /**
     * Send a framed message to the peer.
     * The implementation handles chunking for the underlying transport.
     *
     * @param data The complete logical message bytes
     * @throws TransportException if the send fails
     */
    suspend fun send(data: ByteArray)

    /**
     * Receive framed messages from the peer.
     * Each emission is a complete, reassembled logical message.
     *
     * The flow completes when the connection is closed (by either side).
     */
    fun receive(): Flow<ByteArray>

    /** Whether the connection is currently active */
    val isConnected: Boolean

    /**
     * Close the connection and release resources.
     * Safe to call multiple times.
     */
    suspend fun close()
}

/**
 * Exception type for transport-level errors.
 */
class TransportException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
