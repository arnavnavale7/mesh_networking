package com.meshaid.transport.wifidirect

import android.util.Log
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportException
import com.meshaid.transport.api.TransportPeer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket

/**
 * Concrete implementation of the [TransportConnection] interface using raw TCP sockets.
 *
 * Implements message framing by prefixing payloads with a 4-byte length header.
 * Runs reading loops asynchronously inside Coroutine IO scopes.
 */
class WifiDirectConnection(
    override val peer: TransportPeer,
    private val socket: Socket
) : TransportConnection {

    companion object {
        private const val TAG = "WifiDirectConnection"
    }

    private val inputStream = DataInputStream(socket.getInputStream())
    private val outputStream = DataOutputStream(socket.getOutputStream())
    private val receiveChannel = Channel<ByteArray>(Channel.UNLIMITED)

    private var _isConnected = true
    override val isConnected: Boolean get() = _isConnected && !socket.isClosed

    override val maxPayloadSize: Int get() = 1024 * 1024 // 1 MB over Wi-Fi Direct

    override val estimatedBandwidthBps: Int get() = 1_000_000 // ~1 MB/s over Wi-Fi Direct

    private var readingJob: kotlinx.coroutines.Job? = null

    /**
     * Start the background reading coroutine.
     * Must be called after construction to begin receiving data.
     */
    suspend fun startReading() {
        readingJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                while (_isConnected && !socket.isClosed) {
                    val length = inputStream.readInt()
                    if (length <= 0 || length > maxPayloadSize) {
                        Log.w(TAG, "Invalid message length: $length")
                        continue
                    }
                    val data = ByteArray(length)
                    inputStream.readFully(data)
                    receiveChannel.trySend(data)
                }
            } catch (e: Exception) {
                if (_isConnected) {
                    Log.d(TAG, "Read loop ended: ${e.message}")
                }
            } finally {
                _isConnected = false
                receiveChannel.close()
            }
        }
    }

    override suspend fun send(data: ByteArray) {
        if (!isConnected) throw TransportException("Connection closed")

        withContext(Dispatchers.IO) {
            try {
                outputStream.writeInt(data.size)
                outputStream.write(data)
                outputStream.flush()
            } catch (e: Exception) {
                throw TransportException("Send failed: ${e.message}", e)
            }
        }
    }

    override fun receive(): Flow<ByteArray> = receiveChannel.receiveAsFlow()

    override suspend fun close() {
        _isConnected = false
        readingJob?.cancel()
        try {
            inputStream.close()
            outputStream.close()
            socket.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing connection", e)
        }
        receiveChannel.close()
    }
}
