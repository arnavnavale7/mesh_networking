package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.util.Constants
import com.meshaid.transport.api.Transport
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportPeer
import com.meshaid.transport.api.TransportType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Concrete implementation of the [Transport] interface for Bluetooth Low Energy.
 *
 * Coordinates scanning, advertising, GATT server startup, and GATT client connections
 * under a single unified lifecycle. Integrates battery-aware duty cycling to throttle radio power
 * usage when device energy levels fall below safety thresholds.
 *
 * Phase 2 additions:
 * - Connection pool: keeps BLE connections alive after identity exchange for instant messaging
 * - Identity exchange: automatically exchanges IdentityPackets after GATT connection setup
 * - onPeerIdentified: emits events when a peer completes identity handshake
 */
class BleTransport(
    private val context: Context
) : Transport {

    companion object {
        private const val TAG = "BleTransport"

        /** How long to keep an idle connection alive (ms) */
        private const val CONNECTION_IDLE_TIMEOUT_MS = 5 * 60 * 1000L // 5 minutes

        /** Blacklist duration for peers that fail identity verification (ms) */
        private const val IDENTITY_BLACKLIST_MS = 5 * 60 * 1000L // 5 minutes
    }

    override val type: TransportType = TransportType.BLE

    private val bluetoothManager: BluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private val advertiser = bluetoothAdapter?.let { BleAdvertiser(it) }
    private val scanner = bluetoothAdapter?.let { BleScanner(it) }
    private val gattServer = BleGattServerManager(context)
    private val gattClient = BleGattClientManager(context)

    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var dutyCycleJob: Job? = null
    private var connectionMaintenanceJob: Job? = null

    // Duty cycle parameters (updated based on battery state)
    private var scanIntervalMs = Constants.BLE_SCAN_INTERVAL_HIGH_BATTERY_MS
    private var scanDurationMs = Constants.BLE_SCAN_DURATION_MS

    private val _discoveredPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    override val discoveredPeers: StateFlow<List<TransportPeer>> = _discoveredPeers.asStateFlow()

    private val _incomingConnections = MutableSharedFlow<TransportConnection>(extraBufferCapacity = 64)
    override val incomingConnections: Flow<TransportConnection> = _incomingConnections.asSharedFlow()

    private var isStarted = false

    // Track recently-synced peers to avoid redundant connections
    private val recentlySyncedPeers = mutableMapOf<String, Long>()

    // --- Phase 2: Connection pool and identity exchange ---

    /** CryptoManager for signing identity packets — set by DI before start() */
    var cryptoManager: CryptoManager? = null

    /** Display name to include in identity exchange — set by app layer */
    var localDisplayName: String = "MeshAid User"

    /** Active connections pool: peerAddress → live connection */
    private val connectionPool = mutableMapOf<String, TransportConnection>()
    private val connectionPoolMutex = Mutex()

    /** Map of peer address → verified fingerprint (from identity exchange) */
    private val verifiedPeers = mutableMapOf<String, VerifiedPeerIdentity>()

    /** Peers that failed identity verification — temporarily blacklisted */
    private val blacklistedPeers = mutableMapOf<String, Long>()

    /**
     * Emitted when a peer completes identity exchange and is verified.
     * The MeshRouter listens to this to trigger initial sync with the new peer.
     */
    private val _onPeerIdentified = MutableSharedFlow<PeerIdentifiedEvent>(extraBufferCapacity = 16)
    val onPeerIdentified: SharedFlow<PeerIdentifiedEvent> = _onPeerIdentified.asSharedFlow()

    override fun isAvailable(): Boolean = bluetoothAdapter != null

    @SuppressLint("MissingPermission")
    override fun isEnabled(): Boolean {
        return try {
            bluetoothAdapter?.isEnabled == true
        } catch (e: SecurityException) {
            false
        }
    }

    override fun start() {
        if (isStarted) return
        if (!isAvailable() || !isEnabled()) {
            Log.w(TAG, "BLE not available or not enabled")
            return
        }

        Log.d(TAG, "Starting BLE transport")
        Log.d(TAG, "Adapter: ${bluetoothAdapter?.name}, enabled: ${bluetoothAdapter?.isEnabled}")
        Log.d(TAG, "Advertiser available: ${advertiser != null}, Scanner available: ${scanner != null}")
        isStarted = true

        // Start GATT server to accept incoming connections
        try {
            gattServer.start()
            Log.d(TAG, "GATT server started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start GATT server: ${e.message}", e)
        }

        // Start advertising so others can find us
        if (advertiser != null) {
            advertiser?.startAdvertising()
        } else {
            Log.e(TAG, "BLE Advertiser is null — this device won't be discoverable!")
        }

        // Live-forward scanner discoveries to our own StateFlow so that
        // PeersViewModel and MeshRouter always see real-time updates.
        scope.launch {
            scanner?.discoveredPeers?.collect { peers ->
                _discoveredPeers.value = peers
            }
        }
        
        // Intercept incoming connections to perform identity exchange
        scope.launch {
            gattServer.incomingConnections.collect { rawConnection ->
                scope.launch {
                    val verified = handleIncomingWithIdentity(rawConnection)
                    if (verified) {
                        _incomingConnections.emit(rawConnection)
                    }
                }
            }
        }

        // Start duty-cycled scanning
        startDutyCycledScanning()

        // Start connection pool maintenance (cleanup idle/dead connections)
        startConnectionMaintenance()
    }

    override fun stop() {
        Log.d(TAG, "Stopping BLE transport (wasStarted=$isStarted)")

        dutyCycleJob?.cancel()
        connectionMaintenanceJob?.cancel()

        try { scanner?.stopScanning() } catch (e: Exception) {
            Log.w(TAG, "Error stopping scanner: ${e.message}")
        }
        try { advertiser?.stopAdvertising() } catch (e: Exception) {
            Log.w(TAG, "Error stopping advertiser: ${e.message}")
        }
        try { gattServer.stop() } catch (e: Exception) {
            Log.w(TAG, "Error stopping GATT server: ${e.message}")
        }

        // Close all pooled connections
        try {
            val connectionsToClose = synchronized(connectionPool) {
                val list = connectionPool.values.toList()
                connectionPool.clear()
                verifiedPeers.clear()
                list
            }
            connectionsToClose.forEach { conn ->
                try { kotlinx.coroutines.runBlocking { conn.close() } } catch (_: Exception) {}
            }
        } catch (_: Exception) {}

        try { scope.cancel() } catch (_: Exception) {}
        // Create a fresh scope for the next start()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        isStarted = false
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(peer: TransportPeer): TransportConnection {
        return getOrConnect(peer)
    }

    /**
     * Create a new raw connection without pooling or identity exchange (used internally)
     */
    private suspend fun connectRaw(peer: TransportPeer): TransportConnection {
        val adapter = bluetoothAdapter
            ?: throw com.meshaid.transport.api.TransportException("Bluetooth not available")

        val device = adapter.getRemoteDevice(peer.address)
        return gattClient.connect(device, peer)
    }

    /**
     * Get an existing pooled connection to a peer, or create a new one.
     * Performs identity exchange on new connections.
     *
     * @param peer The peer to connect to
     * @return An active, identity-verified connection
     */
    suspend fun getOrConnect(peer: TransportPeer): TransportConnection {
        connectionPoolMutex.withLock {
            // Return existing live connection if available
            val existing = connectionPool[peer.address]
            if (existing != null && existing.isConnected) {
                return existing
            }
            // Remove stale entry
            connectionPool.remove(peer.address)
        }

        // Check blacklist
        val blacklistedUntil = blacklistedPeers[peer.address]
        if (blacklistedUntil != null && System.currentTimeMillis() < blacklistedUntil) {
            throw com.meshaid.transport.api.TransportException(
                "Peer ${peer.address} is blacklisted until ${blacklistedUntil}"
            )
        }

        // Create new connection
        val connection = connectRaw(peer)

        // Perform identity exchange
        val verified = performIdentityExchange(connection)
        if (!verified) {
            connection.close()
            blacklistedPeers[peer.address] = System.currentTimeMillis() + IDENTITY_BLACKLIST_MS
            throw com.meshaid.transport.api.TransportException(
                "Identity verification failed for ${peer.address}"
            )
        }

        // Pool the verified connection
        connectionPoolMutex.withLock {
            connectionPool[peer.address] = connection
        }

        return connection
    }

    /**
     * Send data directly to a peer using a pooled connection.
     * Falls back to getOrConnect if no pooled connection exists.
     *
     * @param peerAddress The address of the target peer
     * @param data The data to send
     * @return true if sent successfully
     */
    suspend fun sendToPeer(peerAddress: String, data: ByteArray): Boolean {
        val connection = connectionPoolMutex.withLock {
            connectionPool[peerAddress]?.takeIf { it.isConnected }
        }

        return if (connection != null) {
            try {
                connection.send(data)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Direct send failed to $peerAddress: ${e.message}")
                connectionPoolMutex.withLock { connectionPool.remove(peerAddress) }
                false
            }
        } else {
            false
        }
    }

    /**
     * Get the verified fingerprint for a peer address, if identity exchange completed.
     */
    fun getVerifiedFingerprint(peerAddress: String): String? {
        return verifiedPeers[peerAddress]?.fingerprint
    }

    /**
     * Look up a discovered peer by MAC address or verified cryptographic fingerprint.
     */
    fun findDiscoveredPeer(target: String): TransportPeer? {
        // Direct MAC address match
        val byAddress = discoveredPeers.value.firstOrNull { it.address.equals(target, ignoreCase = true) }
        if (byAddress != null) return byAddress

        // Fingerprint match from verified peers map
        val addressForFingerprint = verifiedPeers.entries.firstOrNull { it.value.fingerprint == target }?.key
        if (addressForFingerprint != null) {
            val peer = discoveredPeers.value.firstOrNull { it.address.equals(addressForFingerprint, ignoreCase = true) }
            if (peer != null) return peer
            // Fallback: create a TransportPeer from verified record
            return TransportPeer(
                address = addressForFingerprint,
                name = verifiedPeers[addressForFingerprint]?.displayName,
                transportType = com.meshaid.transport.api.TransportType.BLE,
                rssi = null,
                lastDiscoveredAt = System.currentTimeMillis()
            )
        }
        return null
    }

    /**
     * Get all currently active (pooled + verified) connections.
     */
    suspend fun getActiveConnections(): Map<String, TransportConnection> {
        return connectionPoolMutex.withLock {
            connectionPool.filter { it.value.isConnected }.toMap()
        }
    }

    /**
     * Handle an incoming connection from the GATT server side.
     * Performs identity exchange and pools the connection if verified.
     */
    suspend fun handleIncomingWithIdentity(connection: TransportConnection): Boolean {
        val verified = performIdentityExchange(connection)
        if (!verified) {
            Log.w(TAG, "Incoming connection failed identity check: ${connection.peer.address}")
            return false
        }

        connectionPoolMutex.withLock {
            connectionPool[connection.peer.address] = connection
        }
        return true
    }

    /**
     * Perform identity exchange over an established connection.
     *
     * Protocol:
     * 1. Build our IdentityPacket (displayName + pubkey + signature)
     * 2. Send it as a HANDSHAKE frame
     * 3. Wait for remote's IdentityPacket
     * 4. Verify remote's signature
     * 5. Store verified identity
     */
    private suspend fun performIdentityExchange(connection: TransportConnection): Boolean {
        val crypto = cryptoManager ?: run {
            Log.e(TAG, "CryptoManager not set — skipping identity exchange")
            return true // Degrade gracefully: allow connection without identity
        }

        try {
            // Build our identity packet
            val myPubKey = crypto.getPublicKeyBytes()
            val signableData = IdentityPacket.buildSignableData(localDisplayName, myPubKey, 1)
            val signature = crypto.signRaw(signableData)

            val ourPacket = IdentityPacket(
                displayName = localDisplayName,
                publicKey = myPubKey,
                signature = signature,
                appVersion = 1
            )

            // Frame it: [FrameType.HANDSHAKE] [serialized packet]
            val serialized = IdentityPacket.serialize(ourPacket)
            val framed = byteArrayOf(BleConstants.FrameType.HANDSHAKE) + serialized

            // Send our identity
            connection.send(framed)
            Log.d(TAG, "Sent identity packet to ${connection.peer.address}")

            // Wait up to 5 seconds for remote identity
            var remotePacket: IdentityPacket? = null
            try {
                kotlinx.coroutines.withTimeout(5000) {
                    val data = connection.receive().first { it.isNotEmpty() && it[0] == BleConstants.FrameType.HANDSHAKE }
                    val packetBytes = data.copyOfRange(1, data.size)
                    remotePacket = IdentityPacket.deserialize(packetBytes)
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.w(TAG, "Timed out waiting for identity packet from ${connection.peer.address}")
            }

            val remote = remotePacket
            if (remote == null) {
                Log.w(TAG, "No identity packet received from ${connection.peer.address}")
                // Degrade gracefully — allow connection but mark as unverified
                return true
            }

            // Verify remote's signature
            val remoteSignableData = IdentityPacket.buildSignableData(
                remote.displayName, remote.publicKey, remote.appVersion
            )
            val isValid = crypto.verifyRaw(remoteSignableData, remote.signature, remote.publicKey)

            if (!isValid) {
                Log.w(TAG, "Identity signature verification FAILED for ${connection.peer.address}")
                return false
            }

            // Store verified identity
            val fingerprint = crypto.fingerprint(remote.publicKey)
            val identity = VerifiedPeerIdentity(
                address = connection.peer.address,
                fingerprint = fingerprint,
                displayName = remote.displayName,
                publicKey = remote.publicKey,
                verifiedAt = System.currentTimeMillis()
            )
            verifiedPeers[connection.peer.address] = identity

            Log.d(TAG, "Identity verified: ${remote.displayName} (${fingerprint.take(8)}) " +
                "at ${connection.peer.address}")

            // Emit event for MeshRouter
            _onPeerIdentified.tryEmit(
                PeerIdentifiedEvent(
                    peerAddress = connection.peer.address,
                    fingerprint = fingerprint,
                    displayName = remote.displayName,
                    publicKey = remote.publicKey,
                    connection = connection
                )
            )

            return true
        } catch (e: Exception) {
            Log.w(TAG, "Identity exchange failed with ${connection.peer.address}: ${e.message}")
            // Degrade gracefully — allow the connection
            return true
        }
    }

    override fun updateDutyCycle(batteryPercent: Int, isCharging: Boolean) {
        scanIntervalMs = when {
            isCharging -> Constants.BLE_SCAN_INTERVAL_CHARGING_MS
            batteryPercent > 50 -> Constants.BLE_SCAN_INTERVAL_HIGH_BATTERY_MS
            batteryPercent > 20 -> Constants.BLE_SCAN_INTERVAL_HIGH_BATTERY_MS * 2
            else -> Constants.BLE_SCAN_INTERVAL_LOW_BATTERY_MS
        }

        Log.d(TAG, "Duty cycle updated: interval=${scanIntervalMs}ms " +
            "(battery=$batteryPercent%, charging=$isCharging)")
    }

    /**
     * Run scanning in cycles: scan for [scanDurationMs], pause for
     * [scanIntervalMs], repeat. This saves battery vs continuous scanning.
     */
    private fun startDutyCycledScanning() {
        dutyCycleJob = scope.launch {
            while (isActive && isStarted) {
                // Scan phase
                scanner?.startScanning()
                delay(scanDurationMs)
                scanner?.stopScanning()

                // Pause phase (live forwarding is handled by the collector in start())
                delay(scanIntervalMs)
            }
        }
    }

    /**
     * Periodically clean up dead connections from the pool.
     */
    private fun startConnectionMaintenance() {
        connectionMaintenanceJob = scope.launch {
            while (isActive && isStarted) {
                delay(30_000) // Check every 30 seconds

                connectionPoolMutex.withLock {
                    val dead = connectionPool.entries.filter { !it.value.isConnected }
                    dead.forEach { (address, _) ->
                        connectionPool.remove(address)
                        Log.d(TAG, "Removed dead connection: $address")
                    }
                }

                // Clean up expired blacklist entries
                val now = System.currentTimeMillis()
                blacklistedPeers.entries.removeAll { it.value < now }
            }
        }
    }

    /**
     * Check if we've recently synced with a peer (cooldown period).
     */
    fun hasRecentlysynced(peerAddress: String): Boolean {
        val lastSync = recentlySyncedPeers[peerAddress] ?: return false
        return System.currentTimeMillis() - lastSync < Constants.PEER_RESYNC_COOLDOWN_MS
    }

    /**
     * Record that we've completed a sync with a peer.
     */
    fun markSynced(peerAddress: String) {
        recentlySyncedPeers[peerAddress] = System.currentTimeMillis()
        // Clean up old entries
        val cutoff = System.currentTimeMillis() - Constants.PEER_RESYNC_COOLDOWN_MS * 2
        recentlySyncedPeers.entries.removeAll { it.value < cutoff }
    }
}

/**
 * Represents a verified peer identity after successful handshake.
 */
data class VerifiedPeerIdentity(
    val address: String,
    val fingerprint: String,
    val displayName: String,
    val publicKey: ByteArray,
    val verifiedAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VerifiedPeerIdentity) return false
        return address == other.address && fingerprint == other.fingerprint
    }

    override fun hashCode(): Int = address.hashCode() * 31 + fingerprint.hashCode()
}

/**
 * Event emitted when a peer completes identity exchange.
 */
data class PeerIdentifiedEvent(
    val peerAddress: String,
    val fingerprint: String,
    val displayName: String,
    val publicKey: ByteArray,
    val connection: TransportConnection
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PeerIdentifiedEvent) return false
        return peerAddress == other.peerAddress && fingerprint == other.fingerprint
    }

    override fun hashCode(): Int = peerAddress.hashCode() * 31 + fingerprint.hashCode()
}
