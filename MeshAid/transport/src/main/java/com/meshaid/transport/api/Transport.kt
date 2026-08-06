package com.meshaid.transport.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * A pluggable abstraction interface for underlying communication layers.
 *
 * Exposes a unified API for starting/stopping hardware discovery radios, monitoring peer states,
 * accepting incoming client connections, connecting to remote peers, and dynamically updating
 * advertising intervals to conserve battery power.
 */
interface Transport {

    /** Which transport type this is */
    val type: TransportType

    /**
     * Start the transport — begin advertising and scanning/discovering.
     * This is idempotent; calling start() when already started is a no-op.
     */
    fun start()

    /**
     * Stop the transport — cease advertising and scanning, close all connections.
     * This is idempotent.
     */
    fun stop()

    /** Whether the transport hardware is present on this device */
    fun isAvailable(): Boolean

    /** Whether the transport radio is currently enabled */
    fun isEnabled(): Boolean

    /**
     * Observable list of peers currently discovered by this transport.
     * Updated as peers are discovered and lost.
     */
    val discoveredPeers: StateFlow<List<TransportPeer>>

    /**
     * Flow of incoming connections initiated by remote peers.
     * The mesh layer should collect this to handle sync requests.
     */
    val incomingConnections: Flow<TransportConnection>

    /**
     * Initiate a connection to a discovered peer.
     *
     * @param peer The peer to connect to (must be in [discoveredPeers])
     * @return An active TransportConnection
     * @throws TransportException if connection fails
     */
    suspend fun connect(peer: TransportPeer): TransportConnection

    /**
     * Update the duty cycle parameters based on battery state.
     *
     * @param batteryPercent Current battery level (0-100)
     * @param isCharging Whether the device is plugged in
     */
    fun updateDutyCycle(batteryPercent: Int, isCharging: Boolean)
}
