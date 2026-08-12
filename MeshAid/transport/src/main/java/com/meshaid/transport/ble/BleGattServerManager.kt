package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.util.Log
import android.os.Build
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportException
import com.meshaid.transport.api.TransportPeer
import com.meshaid.transport.api.TransportType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Manages the BLE GATT server for accepting incoming connections.
 *
 * Hosts a custom GATT service with characteristics for bidirectional
 * data exchange. When a remote GATT client connects and writes data,
 * it's reassembled and delivered through the connection's receive flow.
 * Data sent back goes through the notify characteristic.
 */
class BleGattServerManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "BleGattServer"
    }

    private var gattServer: BluetoothGattServer? = null
    private val activeConnections = mutableMapOf<String, BleServerConnection>()

    private val _incomingConnections = MutableSharedFlow<TransportConnection>(
        extraBufferCapacity = 8
    )
    val incomingConnections: SharedFlow<TransportConnection> = _incomingConnections.asSharedFlow()

    private val serverCallback = object : BluetoothGattServerCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(
            device: BluetoothDevice,
            status: Int,
            newState: Int
        ) {
            val address = device.address
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Client connected: $address")
                    val peer = TransportPeer(
                        address = address,
                        name = try { device.name } catch (e: SecurityException) { null },
                        transportType = TransportType.BLE
                    )
                    val connection = BleServerConnection(peer, device)
                    activeConnections[address] = connection
                    _incomingConnections.tryEmit(connection)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Client disconnected: $address")
                    activeConnections.remove(address)?.handleDisconnect()
                }
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (characteristic.uuid == BleConstants.WRITE_CHAR_UUID && value != null) {
                val connection = activeConnections[device.address]
                connection?.onDataReceived(value)

                if (responseNeeded) {
                    gattServer?.sendResponse(
                        device, requestId,
                        BluetoothGatt.GATT_SUCCESS, 0, null
                    )
                }
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (descriptor.uuid == BleConstants.CCCD_UUID) {
                // Client is enabling/disabling notifications
                val connection = activeConnections[device.address]
                connection?.notificationsEnabled =
                    value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)

                if (responseNeeded) {
                    gattServer?.sendResponse(
                        device, requestId,
                        BluetoothGatt.GATT_SUCCESS, 0, null
                    )
                }
            }
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            val connection = activeConnections[device.address]
            connection?.onNotificationSent(status == BluetoothGatt.GATT_SUCCESS)
        }

        override fun onMtuChanged(device: BluetoothDevice, mtu: Int) {
            Log.d(TAG, "MTU changed for ${device.address}: $mtu")
            activeConnections[device.address]?.negotiatedMtu = mtu
        }
    }

    /**
     * Open the GATT server and register the MeshAid service.
     */
    @SuppressLint("MissingPermission")
    fun start() {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        gattServer = bluetoothManager.openGattServer(context, serverCallback)

        if (gattServer == null) {
            Log.e(TAG, "Failed to open GATT server")
            return
        }

        // Create the MeshAid service
        val service = BluetoothGattService(
            BleConstants.SERVICE_UUID,
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        // Write characteristic (client → server)
        val writeChar = BluetoothGattCharacteristic(
            BleConstants.WRITE_CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_WRITE or
                BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
            BluetoothGattCharacteristic.PERMISSION_WRITE
        )

        // Notify characteristic (server → client)
        val notifyChar = BluetoothGattCharacteristic(
            BleConstants.NOTIFY_CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or
                BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        // CCCD descriptor for enabling notifications
        val cccd = BluetoothGattDescriptor(
            BleConstants.CCCD_UUID,
            BluetoothGattDescriptor.PERMISSION_READ or
                BluetoothGattDescriptor.PERMISSION_WRITE
        )
        notifyChar.addDescriptor(cccd)

        service.addCharacteristic(writeChar)
        service.addCharacteristic(notifyChar)

        gattServer?.addService(service)
        Log.d(TAG, "GATT server started with MeshAid service")
    }

    /**
     * Close the GATT server and all connections.
     */
    @SuppressLint("MissingPermission")
    fun stop() {
        activeConnections.values.forEach { it.handleDisconnect() }
        activeConnections.clear()
        try {
            gattServer?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing GATT server", e)
        }
        gattServer = null
    }

    /**
     * Server-side connection implementation.
     */
    @SuppressLint("MissingPermission")
    inner class BleServerConnection(
        override val peer: TransportPeer,
        private val device: BluetoothDevice
    ) : TransportConnection {

        var negotiatedMtu: Int = BleConstants.DEFAULT_MTU
        var notificationsEnabled = false
        private var _isConnected = true

        override val isConnected: Boolean get() = _isConnected
        override val maxPayloadSize: Int get() = 64 * 1024
        override val estimatedBandwidthBps: Int get() = 5_000

        private val receiveChannel = Channel<ByteArray>(Channel.UNLIMITED)

        // Reassembly buffer
        private var incomingBuffer: ByteBuffer? = null
        private var expectedLength = 0

        fun onDataReceived(chunk: ByteArray) {
            if (incomingBuffer == null) {
                if (chunk.size < 4) return
                expectedLength = ByteBuffer.wrap(chunk, 0, 4)
                    .order(ByteOrder.BIG_ENDIAN).getInt()

                if (expectedLength <= 0 || expectedLength > maxPayloadSize) {
                    Log.w(TAG, "Invalid message length: $expectedLength")
                    return
                }

                incomingBuffer = ByteBuffer.allocate(expectedLength)
                val payload = chunk.copyOfRange(4, chunk.size)
                incomingBuffer!!.put(payload)
            } else {
                incomingBuffer!!.put(chunk)
            }

            if (incomingBuffer != null && incomingBuffer!!.position() >= expectedLength) {
                incomingBuffer!!.flip()
                val completeMessage = ByteArray(expectedLength)
                incomingBuffer!!.get(completeMessage)
                incomingBuffer = null
                expectedLength = 0
                receiveChannel.trySend(completeMessage)
            }
        }

        private val sendMutex = Mutex()
        @Volatile private var activeNotificationDeferred: CompletableDeferred<Boolean>? = null

        fun onNotificationSent(success: Boolean) {
            try {
                activeNotificationDeferred?.complete(success)
            } catch (_: IllegalStateException) {
                // Already completed
            }
        }

        fun handleDisconnect() {
            _isConnected = false
            activeNotificationDeferred?.complete(false)
            receiveChannel.close()
        }

        override suspend fun send(data: ByteArray): Unit = sendMutex.withLock {
            // Wait for up to 10 seconds for the client to discover services and enable notifications
            if (!notificationsEnabled) {
                var waitedMs = 0
                while (!notificationsEnabled && waitedMs < 10000) {
                    kotlinx.coroutines.delay(100)
                    waitedMs += 100
                }

                if (!notificationsEnabled) {
                    throw TransportException("Notifications not enabled by client within timeout")
                }
            }

            val server = gattServer ?: throw TransportException("GATT server closed")
            val service = server.getService(BleConstants.SERVICE_UUID)
                ?: throw TransportException("Service not found")
            val notifyChar = service.getCharacteristic(BleConstants.NOTIFY_CHAR_UUID)
                ?: throw TransportException("Notify characteristic not found")

            // Frame: [4 bytes length] [payload]
            val framed = ByteBuffer.allocate(4 + data.size)
                .order(ByteOrder.BIG_ENDIAN)
                .putInt(data.size)
                .put(data)
                .array()

            val chunkSize = maxOf(BleConstants.MIN_MTU - BleConstants.ATT_OVERHEAD, negotiatedMtu - BleConstants.ATT_OVERHEAD)
            var offset = 0
            while (offset < framed.size) {
                val end = minOf(offset + chunkSize, framed.size)
                val chunk = framed.copyOfRange(offset, end)

                val deferred = CompletableDeferred<Boolean>()
                activeNotificationDeferred = deferred

                notifyChar.value = chunk
                val notified = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val status = server.notifyCharacteristicChanged(device, notifyChar, false, chunk)
                    status == BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    server.notifyCharacteristicChanged(device, notifyChar, false)
                }

                if (!notified) {
                    activeNotificationDeferred = null
                    throw TransportException("Failed to notify characteristic at offset $offset")
                }

                try {
                    withTimeout(2000L) {
                        deferred.await()
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.w(TAG, "GATT notification timeout at offset $offset, continuing with fallback pacing")
                } finally {
                    activeNotificationDeferred = null
                }

                offset = end
            }
        }

        override fun receive(): Flow<ByteArray> = receiveChannel.receiveAsFlow()

        override suspend fun close() {
            _isConnected = false
            receiveChannel.close()
            try {
                gattServer?.cancelConnection(device)
            } catch (e: Exception) {
                Log.e(TAG, "Error cancelling server connection", e)
            }
        }
    }
}
