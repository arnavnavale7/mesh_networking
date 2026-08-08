package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.BatteryManager
import android.util.Log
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Concrete implementation of the [Transport] interface for Bluetooth Low Energy.
 *
 * Coordinates scanning, advertising, GATT server startup, and GATT client connections
 * under a single unified lifecycle. Integrates battery-aware duty cycling to throttle radio power
 * usage when device energy levels fall below safety thresholds.
 */
class BleTransport(
    private val context: Context
) : Transport {

    companion object {
        private const val TAG = "BleTransport"
    }

    override val type: TransportType = TransportType.BLE

    private val bluetoothManager: BluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private val advertiser = bluetoothAdapter?.let { BleAdvertiser(it) }
    private val scanner = bluetoothAdapter?.let { BleScanner(it) }
    private val gattServer = BleGattServerManager(context)
    private val gattClient = BleGattClientManager(context)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var dutyCycleJob: Job? = null

    // Duty cycle parameters (updated based on battery state)
    private var scanIntervalMs = Constants.BLE_SCAN_INTERVAL_HIGH_BATTERY_MS
    private var scanDurationMs = Constants.BLE_SCAN_DURATION_MS

    private val _discoveredPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    override val discoveredPeers: StateFlow<List<TransportPeer>> = _discoveredPeers.asStateFlow()

    override val incomingConnections: Flow<TransportConnection>
        get() = gattServer.incomingConnections

    private var isStarted = false

    // Track recently-synced peers to avoid redundant connections
    private val recentlySyncedPeers = mutableMapOf<String, Long>()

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
        isStarted = true

        // Start GATT server to accept incoming connections
        gattServer.start()

        // Start advertising so others can find us
        advertiser?.startAdvertising()

        // Live-forward scanner discoveries to our own StateFlow so that
        // PeersViewModel and MeshRouter always see real-time updates.
        // Previously this was a stale snapshot copied once per duty-cycle
        // *after* stopScanning() — causing peers to be invisible until the
        // next cycle end.
        scope.launch {
            scanner?.discoveredPeers?.collect { peers ->
                _discoveredPeers.value = peers
            }
        }

        // Start duty-cycled scanning
        startDutyCycledScanning()
    }

    override fun stop() {
        if (!isStarted) return

        Log.d(TAG, "Stopping BLE transport")
        isStarted = false

        dutyCycleJob?.cancel()
        scanner?.stopScanning()
        advertiser?.stopAdvertising()
        gattServer.stop()
        scope.cancel()
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(peer: TransportPeer): TransportConnection {
        val adapter = bluetoothAdapter
            ?: throw com.meshaid.transport.api.TransportException("Bluetooth not available")

        val device = adapter.getRemoteDevice(peer.address)
        return gattClient.connect(device, peer)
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
