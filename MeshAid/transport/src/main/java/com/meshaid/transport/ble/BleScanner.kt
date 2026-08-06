package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.ParcelUuid
import android.util.Log
import com.meshaid.transport.api.TransportPeer
import com.meshaid.transport.api.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates and executes Bluetooth Low Energy (BLE) central scanning.
 *
 * Configures hardware filters to target the custom MeshAid Service UUID (minimizing background
 * battery drain), maps discoveries into [TransportPeer] objects, and periodically prunes
 * stale, inactive peers from the active peer list.
 */
class BleScanner(
    private val bluetoothAdapter: BluetoothAdapter
) {
    companion object {
        private const val TAG = "BleScanner"
        /** Remove peers from the discovered list if not seen for this long */
        private const val PEER_STALE_TIMEOUT_MS = 60_000L
    }

    private var scanner: BluetoothLeScanner? = null
    private var isScanning = false

    private val _discoveredPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<TransportPeer>> = _discoveredPeers.asStateFlow()

    // Track peers with their last-seen time for staleness checks
    private val peerMap = mutableMapOf<String, TransportPeer>()

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val address = device.address ?: return
            val name = try { device.name } catch (e: SecurityException) { null }
            val rssi = result.rssi

            val peer = TransportPeer(
                address = address,
                name = name,
                transportType = TransportType.BLE,
                rssi = rssi,
                lastDiscoveredAt = System.currentTimeMillis()
            )

            synchronized(peerMap) {
                peerMap[address] = peer
                pruneStale()
                _discoveredPeers.value = peerMap.values.toList()
            }

            Log.d(TAG, "Discovered peer: $address (${name ?: "unnamed"}) rssi=$rssi")
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed: error=$errorCode")
            isScanning = false
        }
    }

    /**
     * Start scanning for MeshAid peers.
     */
    @SuppressLint("MissingPermission")
    fun startScanning() {
        if (isScanning) return

        scanner = bluetoothAdapter.bluetoothLeScanner
        if (scanner == null) {
            Log.e(TAG, "BLE Scanner not available")
            return
        }

        // Filter to only discover devices advertising our service UUID
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0) // Immediate callback per result
            .build()

        try {
            scanner?.startScan(listOf(filter), settings, scanCallback)
            isScanning = true
            Log.d(TAG, "BLE scanning started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start scanning", e)
        }
    }

    /**
     * Stop scanning.
     */
    @SuppressLint("MissingPermission")
    fun stopScanning() {
        if (!isScanning) return

        try {
            scanner?.stopScan(scanCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop scanning", e)
        }
        isScanning = false
    }

    /**
     * Remove peers that haven't been seen recently.
     */
    private fun pruneStale() {
        val cutoff = System.currentTimeMillis() - PEER_STALE_TIMEOUT_MS
        peerMap.entries.removeAll { it.value.lastDiscoveredAt < cutoff }
    }

    /**
     * Clear all discovered peers.
     */
    fun clearPeers() {
        synchronized(peerMap) {
            peerMap.clear()
            _discoveredPeers.value = emptyList()
        }
    }

    fun isCurrentlyScanning(): Boolean = isScanning
}
