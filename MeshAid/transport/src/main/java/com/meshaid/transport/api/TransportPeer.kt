package com.meshaid.transport.api

/**
 * Represents a physical remote node discovered on a specific transport medium.
 *
 * Captures transport-layer metadata (such as MAC addresses, signal indicators, and radio types)
 * before resolving the node to a cryptographically validated mesh-level peer identity.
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
