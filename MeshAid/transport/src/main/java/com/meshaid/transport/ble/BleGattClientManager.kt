package com.meshaid.transport.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import android.bluetooth.BluetoothStatusCodes
import android.os.Build
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportException
import com.meshaid.transport.api.TransportPeer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * GATT client that connects to a remote device's GATT server
 * and provides a framed bidirectional data channel.
 *
 * Protocol:
 * - Client writes data to the server's WRITE characteristic
 * - Client receives data via notifications on the NOTIFY characteristic
 * - Large messages are chunked to fit within the negotiated MTU
 */
class BleGattClientManager(
    private val context: Context
) {
    companion object {
        private const val TAG = "BleGattClient"
    }

    /**
     * Connect to a remote BLE device and return a TransportConnection.
     */
    @SuppressLint("MissingPermission")
    suspend fun connect(device: BluetoothDevice, transportPeer: TransportPeer): TransportConnection {
        return withTimeout(BleConstants.CONNECTION_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val connection = BleClientConnection(transportPeer)

                val gattCallback = object : BluetoothGattCallback() {
                    override fun onConnectionStateChange(
                        gatt: BluetoothGatt,
                        status: Int,
                        newState: Int
                    ) {
                        when (newState) {
                            BluetoothProfile.STATE_CONNECTED -> {
                                Log.d(TAG, "Connected to ${transportPeer.address}")
                                connection.gatt = gatt
                                gatt.requestMtu(BleConstants.DESIRED_MTU)
                            }
                            BluetoothProfile.STATE_DISCONNECTED -> {
                                Log.d(TAG, "Disconnected from ${transportPeer.address}")
                                connection.handleDisconnect()
                                if (!connection.isSetUp) {
                                    cont.resumeWithException(
                                        TransportException("Connection failed: status=$status")
                                    )
                                }
                            }
                        }
                    }

                    override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            Log.d(TAG, "MTU negotiated: $mtu")
                            connection.negotiatedMtu = mtu
                            gatt.discoverServices()
                        } else {
                            Log.w(TAG, "MTU negotiation failed, using default")
                            connection.negotiatedMtu = BleConstants.DEFAULT_MTU
                            gatt.discoverServices()
                        }
                    }

                    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                        if (status != BluetoothGatt.GATT_SUCCESS) {
                            cont.resumeWithException(
                                TransportException("Service discovery failed: status=$status")
                            )
                            return
                        }

                        val service = gatt.getService(BleConstants.SERVICE_UUID)
                        if (service == null) {
                            cont.resumeWithException(
                                TransportException("MeshAid service not found on peer")
                            )
                            return
                        }

                        connection.writeChar = service.getCharacteristic(BleConstants.WRITE_CHAR_UUID)
                        connection.notifyChar = service.getCharacteristic(BleConstants.NOTIFY_CHAR_UUID)

                        if (connection.writeChar == null || connection.notifyChar == null) {
                            cont.resumeWithException(
                                TransportException("Required characteristics not found")
                            )
                            return
                        }

                        // Enable notifications on the notify characteristic
                        gatt.setCharacteristicNotification(connection.notifyChar!!, true)
                        val descriptor = connection.notifyChar!!
                            .getDescriptor(BleConstants.CCCD_UUID)
                        if (descriptor != null) {
                            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            gatt.writeDescriptor(descriptor)
                        } else {
                            // No CCCD — notifications may still work on some devices
                            connection.isSetUp = true
                            cont.resume(connection)
                        }
                    }

                    override fun onDescriptorWrite(
                        gatt: BluetoothGatt,
                        descriptor: BluetoothGattDescriptor,
                        status: Int
                    ) {
                        if (descriptor.uuid == BleConstants.CCCD_UUID) {
                            if (status == BluetoothGatt.GATT_SUCCESS) {
                                Log.d(TAG, "Notifications enabled")
                                connection.isSetUp = true
                                cont.resume(connection)
                            } else {
                                cont.resumeWithException(
                                    TransportException("Failed to enable notifications")
                                )
                            }
                        }
                    }

                    @Deprecated("Deprecated in API 33, but needed for API 29-32 compat")
                    override fun onCharacteristicChanged(
                        gatt: BluetoothGatt,
                        characteristic: BluetoothGattCharacteristic
                    ) {
                        if (characteristic.uuid == BleConstants.NOTIFY_CHAR_UUID) {
                            val data = characteristic.value ?: return
                            connection.onDataReceived(data)
                        }
                    }

                    override fun onCharacteristicWrite(
                        gatt: BluetoothGatt,
                        characteristic: BluetoothGattCharacteristic,
                        status: Int
                    ) {
                        connection.onWriteComplete(status == BluetoothGatt.GATT_SUCCESS)
                    }
                }

                val gatt = device.connectGatt(
                    context,
                    false, // Don't autoConnect — we want immediate connection
                    gattCallback,
                    BluetoothDevice.TRANSPORT_LE
                )

                cont.invokeOnCancellation {
                    gatt?.close()
                }
            }
        }
    }

    /**
     * Inner class implementing TransportConnection for GATT client connections.
     */
    @SuppressLint("MissingPermission")
    inner class BleClientConnection(
        override val peer: TransportPeer
    ) : TransportConnection {

        var gatt: BluetoothGatt? = null
        var writeChar: BluetoothGattCharacteristic? = null
        var notifyChar: BluetoothGattCharacteristic? = null
        var negotiatedMtu: Int = BleConstants.DEFAULT_MTU
        var isSetUp = false

        private var _isConnected = true
        override val isConnected: Boolean get() = _isConnected

        override val maxPayloadSize: Int
            get() = 64 * 1024 // 64 KB practical limit for a single message

        override val estimatedBandwidthBps: Int
            get() = 5_000 // ~5 KB/s typical for BLE GATT

        private val receiveChannel = Channel<ByteArray>(Channel.UNLIMITED)
        private val sendMutex = Mutex()
        @Volatile private var activeWriteDeferred: CompletableDeferred<Boolean>? = null

        // Reassembly buffer for chunked incoming data
        private var incomingBuffer: ByteBuffer? = null
        private var expectedLength = 0

        /**
         * Called when data arrives on the notify characteristic.
         * Handles reassembly of chunked messages.
         */
        fun onDataReceived(chunk: ByteArray) {
            if (incomingBuffer == null) {
                // First chunk — read the 4-byte length header
                if (chunk.size < 4) {
                    Log.w(TAG, "Received chunk too small for header: ${chunk.size}")
                    return
                }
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
                // Continuation chunk
                incomingBuffer!!.put(chunk)
            }

            // Check if we have the complete message
            if (incomingBuffer != null && incomingBuffer!!.position() >= expectedLength) {
                incomingBuffer!!.flip()
                val completeMessage = ByteArray(expectedLength)
                incomingBuffer!!.get(completeMessage)
                incomingBuffer = null
                expectedLength = 0

                receiveChannel.trySend(completeMessage)
            }
        }

        fun onWriteComplete(success: Boolean) {
            try {
                activeWriteDeferred?.complete(success)
            } catch (_: IllegalStateException) {
                // Already completed
            }
        }

        fun handleDisconnect() {
            _isConnected = false
            activeWriteDeferred?.complete(false)
            receiveChannel.close()
        }

        override suspend fun send(data: ByteArray): Unit = sendMutex.withLock {
            val gattInstance = gatt ?: throw TransportException("Not connected")
            val char = writeChar ?: throw TransportException("Write characteristic not available")

            // Frame: [4 bytes length] [payload]
            val framed = ByteBuffer.allocate(4 + data.size)
                .order(ByteOrder.BIG_ENDIAN)
                .putInt(data.size)
                .put(data)
                .array()

            // Chunk and send sequentially awaiting GATT write callback
            val chunkSize = maxOf(BleConstants.MIN_MTU - BleConstants.ATT_OVERHEAD, negotiatedMtu - BleConstants.ATT_OVERHEAD)
            var offset = 0
            while (offset < framed.size) {
                val end = minOf(offset + chunkSize, framed.size)
                val chunk = framed.copyOfRange(offset, end)

                val deferred = CompletableDeferred<Boolean>()
                activeWriteDeferred = deferred

                char.value = chunk
                char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT

                val writeInitiated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val res = gattInstance.writeCharacteristic(char, chunk, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
                    res == BluetoothStatusCodes.SUCCESS
                } else {
                    gattInstance.writeCharacteristic(char)
                }

                if (!writeInitiated) {
                    activeWriteDeferred = null
                    throw TransportException("Failed to initiate GATT write at offset $offset")
                }

                val success = try {
                    withTimeout(2000L) {
                        deferred.await()
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.w(TAG, "GATT write timeout at offset $offset, continuing with fallback pacing")
                    true
                } finally {
                    activeWriteDeferred = null
                }

                if (!success) {
                    throw TransportException("GATT write failed with error status at offset $offset")
                }

                offset = end
            }
        }

        override fun receive(): Flow<ByteArray> = receiveChannel.receiveAsFlow()

        override suspend fun close() {
            _isConnected = false
            receiveChannel.close()
            try {
                gatt?.disconnect()
                gatt?.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing GATT client", e)
            }
            gatt = null
        }
    }
}
