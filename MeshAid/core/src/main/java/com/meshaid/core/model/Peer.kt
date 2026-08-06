package com.meshaid.core.model

/**
 * Represents a logical peer device discovered on the mesh network.
 *
 * Encapsulates status flags, connection parameters, identity fingerprints, cryptographic public keys,
 * and transmission quality metrics (like signal strength indicators).
 */
data class Peer(
    /** Public key fingerprint — serves as the unique device identity */
    val publicKeyFingerprint: String,

    /** User-chosen display name */
    val displayName: String,

    /** Full public key bytes for signature verification */
    val publicKey: ByteArray,

    /** How this peer was discovered / is currently connected */
    val connectionType: ConnectionType,

    /** Unix ms when we last communicated with this peer */
    val lastSeenAt: Long,

    /** Approximate signal strength indicator (RSSI for BLE) */
    val signalStrength: Int? = null,

    /** Number of messages successfully exchanged in the last sync */
    val lastSyncMessageCount: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Peer) return false
        return publicKeyFingerprint == other.publicKeyFingerprint
    }

    override fun hashCode(): Int = publicKeyFingerprint.hashCode()
}

enum class ConnectionType {
    BLE,
    WIFI_DIRECT,
    WIFI_AWARE,
    UNKNOWN
}
