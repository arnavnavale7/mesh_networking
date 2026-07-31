package com.meshaid.transport.ble

import java.util.UUID

/**
 * BLE-specific constants for the MeshAid GATT service.
 */
object BleConstants {
    /** Custom GATT service UUID for MeshAid device discovery */
    val SERVICE_UUID: UUID = UUID.fromString("0000AAAA-0000-1000-8000-00805F9B34FB")

    /** Characteristic for writing data to the GATT server (client → server) */
    val WRITE_CHAR_UUID: UUID = UUID.fromString("0000AAAB-0000-1000-8000-00805F9B34FB")

    /** Characteristic for receiving notifications from the GATT server (server → client) */
    val NOTIFY_CHAR_UUID: UUID = UUID.fromString("0000AAAC-0000-1000-8000-00805F9B34FB")

    /** Client Characteristic Configuration Descriptor for enabling notifications */
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

    /** Desired MTU to negotiate (max allowed by BLE spec) */
    const val DESIRED_MTU = 517

    /** Minimum usable MTU */
    const val MIN_MTU = 23

    /** Default MTU before negotiation */
    const val DEFAULT_MTU = 23

    /** ATT overhead subtracted from MTU to get max characteristic value size */
    const val ATT_OVERHEAD = 3

    // --- Frame protocol ---
    // Each logical message sent over GATT is framed as:
    // [4 bytes: total length (big-endian)] [1 byte: message type] [payload]
    // If total exceeds (MTU - ATT_OVERHEAD), it's chunked across multiple writes/notifications.

    /** Frame header size: 4 bytes length + 1 byte type */
    const val FRAME_HEADER_SIZE = 5

    /** Chunk header size: 2 bytes chunk index + 2 bytes total chunks */
    const val CHUNK_HEADER_SIZE = 4

    /** Protocol message types sent over GATT */
    object FrameType {
        /** Bloom filter manifest from this device */
        const val MANIFEST: Byte = 0x01

        /** List of message IDs this device wants to pull */
        const val PULL_REQUEST: Byte = 0x02

        /** A complete message envelope */
        const val MESSAGE: Byte = 0x03

        /** Sync complete signal */
        const val SYNC_COMPLETE: Byte = 0x04

        /** Initial handshake with device identity */
        const val HANDSHAKE: Byte = 0x05
    }

    // --- Advertising ---

    /** BLE advertising manufacturer data company ID (custom/test range) */
    const val MANUFACTURER_ID = 0xFFFF

    /** Maximum time to wait for a GATT connection (ms) */
    const val CONNECTION_TIMEOUT_MS = 10_000L

    /** Maximum time for a complete sync session (ms) */
    const val SYNC_SESSION_TIMEOUT_MS = 30_000L
}
