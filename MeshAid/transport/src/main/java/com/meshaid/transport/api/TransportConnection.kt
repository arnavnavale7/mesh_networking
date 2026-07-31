package com.meshaid.transport.api

import kotlinx.coroutines.flow.Flow

/**
 * Represents an active bidirectional data connection to a peer.
 *
 * The connection provides a simple byte-stream abstraction over
 * the underlying transport (BLE GATT, Wi-Fi Direct socket, etc.).
 *
 * Messages are framed: each logical message is prefixed with a
 * 4-byte big-endian length header followed by the payload bytes.
 * The implementation handles chunking for transports with limited
 * MTU (e.g., BLE GATT characteristics).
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
