package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.os.ParcelUuid
import android.util.Log

/**
 * Coordinates and executes Bluetooth Low Energy (BLE) peripheral advertising.
 *
 * Configures the BLE advertisement payload with custom MeshAid Service UUIDs, manages
 * start/stop request state transitions, and leverages system callbacks to verify success.
 */
class BleAdvertiser(
    private val bluetoothAdapter: BluetoothAdapter
) {
    companion object {
        private const val TAG = "BleAdvertiser"
    }

    private var advertiser: BluetoothLeAdvertiser? = null
    private var isAdvertising = false

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            Log.d(TAG, "Advertising started successfully")
            isAdvertising = true
        }

        override fun onStartFailure(errorCode: Int) {
            Log.e(TAG, "Advertising failed to start: error=$errorCode")
            isAdvertising = false
        }
    }

    /**
     * Start BLE advertising with our service UUID.
     */
    @SuppressLint("MissingPermission")
    fun startAdvertising() {
        if (isAdvertising) return

        Log.d(TAG, "Attempting to start BLE advertising...")
        Log.d(TAG, "Adapter: ${bluetoothAdapter.name}, " +
            "multiAdv=${bluetoothAdapter.isMultipleAdvertisementSupported}")

        advertiser = bluetoothAdapter.bluetoothLeAdvertiser
        if (advertiser == null) {
            Log.e(TAG, "BLE Advertiser not available on this device " +
                "(isMultipleAdvertisementSupported=${bluetoothAdapter.isMultipleAdvertisementSupported})")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .setTimeout(0) // Advertise indefinitely
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false) // Save space in the adv packet
            .setIncludeTxPowerLevel(false)
            .addServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
            .build()

        try {
            Log.d(TAG, "Calling startAdvertising with UUID: ${BleConstants.SERVICE_UUID}")
            advertiser?.startAdvertising(settings, data, advertiseCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start advertising: ${e.message}", e)
        }
    }

    /**
     * Stop BLE advertising.
     */
    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        if (!isAdvertising) return

        try {
            advertiser?.stopAdvertising(advertiseCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop advertising", e)
        }
        isAdvertising = false
    }

    fun isCurrentlyAdvertising(): Boolean = isAdvertising
}
