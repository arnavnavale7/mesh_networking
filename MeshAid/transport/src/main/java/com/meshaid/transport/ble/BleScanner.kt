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
 * Uses a dual-scan strategy for maximum compatibility across Android devices:
 * 1. Primary: Filtered scan targeting only our MeshAid Service UUID (battery-efficient)
 * 2. Fallback: Unfiltered scan that checks service UUIDs in the scan result data
 *    (works on devices where hardware-level UUID filtering is unreliable)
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
    private var useUnfilteredScan = false

    private val _discoveredPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<TransportPeer>> = _discoveredPeers.asStateFlow()

    // Track peers with their last-seen time for staleness checks
    private val peerMap = mutableMapOf<String, TransportPeer>()

    private val meshAidParcelUuid = ParcelUuid(BleConstants.SERVICE_UUID)

    /**
     * Callback for filtered scan (only MeshAid devices).
     */
    private val filteredScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            handleScanResult(result, "filtered")
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Filtered scan failed: error=$errorCode — falling back to unfiltered scan")
            isScanning = false
            useUnfilteredScan = true
            // Try unfiltered scan as fallback
            startUnfilteredScan()
        }
    }

    /**
     * Callback for unfiltered scan (all BLE devices, we check UUID manually).
     */
    private val unfilteredScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            // Check if this device is advertising our MeshAid service UUID
            val serviceUuids = result.scanRecord?.serviceUuids
            if (serviceUuids != null && serviceUuids.contains(meshAidParcelUuid)) {
                handleScanResult(result, "unfiltered")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Unfiltered scan also failed: error=$errorCode")
            isScanning = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleScanResult(result: ScanResult, source: String) {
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
            val isNew = !peerMap.containsKey(address)
            peerMap[address] = peer
            pruneStale()
            _discoveredPeers.value = peerMap.values.toList()
            if (isNew) {
                Log.i(TAG, "NEW MeshAid peer discovered via $source scan: " +
                    "$address (${name ?: "unnamed"}) rssi=$rssi " +
                    "[total peers: ${peerMap.size}]")
            }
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
            Log.e(TAG, "BLE Scanner not available — bluetoothLeScanner is null")
            return
        }

        if (useUnfilteredScan) {
            startUnfilteredScan()
        } else {
            startFilteredScan()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startFilteredScan() {
        val filter = ScanFilter.Builder()
            .setServiceUuid(meshAidParcelUuid)
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()

        try {
            scanner?.startScan(listOf(filter), settings, filteredScanCallback)
            isScanning = true
            Log.d(TAG, "BLE filtered scanning started (UUID: ${BleConstants.SERVICE_UUID})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start filtered scanning, trying unfiltered", e)
            useUnfilteredScan = true
            startUnfilteredScan()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startUnfilteredScan() {
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()

        try {
            scanner?.startScan(null, settings, unfilteredScanCallback)
            isScanning = true
            Log.d(TAG, "BLE unfiltered scanning started (checking UUID in results)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start unfiltered scanning", e)
        }
    }

    /**
     * Stop scanning.
     */
    @SuppressLint("MissingPermission")
    fun stopScanning() {
        if (!isScanning) return

        try {
            if (useUnfilteredScan) {
                scanner?.stopScan(unfilteredScanCallback)
            } else {
                scanner?.stopScan(filteredScanCallback)
            }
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
