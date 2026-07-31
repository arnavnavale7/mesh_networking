package com.meshaid.transport.api

/**
 * Represents a peer device discovered by a transport layer.
 * This is the transport-level view of a peer — it knows about
 * the physical connection but not about mesh identity (public keys, etc.).
 * The mesh layer maps TransportPeers to mesh-level Peer identities.
 */
data class TransportPeer(
    /** Transport-level identifier (e.g., BLE MAC address, Wi-Fi Direct device address) */
    val address: String,

    /** Optional human-readable name from the transport layer */
    val name: String? = null,

    /** Which transport discovered this peer */
    val transportType: TransportType,

    /** Signal strength indicator (RSSI for BLE, signal level for Wi-Fi) */
    val rssi: Int? = null,

    /** Unix ms when this peer was last discovered/seen */
    val lastDiscoveredAt: Long = System.currentTimeMillis()
)
