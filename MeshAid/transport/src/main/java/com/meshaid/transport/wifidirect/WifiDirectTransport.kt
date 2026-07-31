package com.meshaid.transport.wifidirect

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import android.util.Log
import com.meshaid.core.util.Constants
import com.meshaid.transport.api.Transport
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportException
import com.meshaid.transport.api.TransportPeer
import com.meshaid.transport.api.TransportType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Wi-Fi Direct transport for higher-bandwidth data transfer.
 *
 * Used as an upgrade path from BLE when there's a large volume
 * of messages to sync. BLE handles discovery and manifest exchange,
 * then the sync engine escalates to Wi-Fi Direct for bulk transfer
 * when the data exceeds the configured threshold.
 *
 * Uses WifiP2pManager for peer discovery and group formation,
 * then TCP sockets over the Wi-Fi Direct group for data transfer.
 */
class WifiDirectTransport(
    private val context: Context
) : Transport {

    companion object {
        private const val TAG = "WifiDirectTransport"
    }

    override val type: TransportType = TransportType.WIFI_DIRECT

    private var wifiP2pManager: WifiP2pManager? = null
    private var channel: WifiP2pManager.Channel? = null
    private var receiver: BroadcastReceiver? = null
    private var isStarted = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _discoveredPeers = MutableStateFlow<List<TransportPeer>>(emptyList())
    override val discoveredPeers: StateFlow<List<TransportPeer>> = _discoveredPeers.asStateFlow()

    private val _incomingConnections = Channel<TransportConnection>(Channel.BUFFERED)
    override val incomingConnections: Flow<TransportConnection> = _incomingConnections.receiveAsFlow()

    private var serverSocket: ServerSocket? = null
    private var connectionDeferred: CompletableDeferred<WifiP2pInfo>? = null

    override fun isAvailable(): Boolean {
        return context.packageManager.hasSystemFeature("android.hardware.wifi.direct")
    }

    override fun isEnabled(): Boolean {
        // Wi-Fi Direct requires Wi-Fi to be enabled
        val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        return wifiManager?.isWifiEnabled == true
    }

    @SuppressLint("MissingPermission")
    override fun start() {
        if (isStarted) return

        wifiP2pManager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        channel = wifiP2pManager?.initialize(context, Looper.getMainLooper(), null)

        if (wifiP2pManager == null || channel == null) {
            Log.e(TAG, "Wi-Fi Direct not available")
            return
        }

        // Register broadcast receiver for Wi-Fi P2P events
        receiver = WifiDirectBroadcastReceiver()
        val intentFilter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        context.registerReceiver(receiver, intentFilter)

        // Start listening for incoming connections
        startServerSocket()

        isStarted = true
        Log.d(TAG, "Wi-Fi Direct transport started")
    }

    override fun stop() {
        if (!isStarted) return

        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unregister receiver", e)
        }

        serverSocket?.close()
        serverSocket = null
        channel?.close()
        isStarted = false
        Log.d(TAG, "Wi-Fi Direct transport stopped")
    }

    /**
     * Discover Wi-Fi Direct peers.
     */
    @SuppressLint("MissingPermission")
    fun discoverPeers() {
        wifiP2pManager?.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                Log.d(TAG, "Peer discovery initiated")
            }
            override fun onFailure(reason: Int) {
                Log.e(TAG, "Peer discovery failed: reason=$reason")
            }
        })
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(peer: TransportPeer): TransportConnection {
        val config = WifiP2pConfig().apply {
            deviceAddress = peer.address
        }

        connectionDeferred = CompletableDeferred()

        wifiP2pManager?.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                Log.d(TAG, "Connection initiated to ${peer.address}")
            }
            override fun onFailure(reason: Int) {
                connectionDeferred?.completeExceptionally(
                    TransportException("Wi-Fi Direct connection failed: reason=$reason")
                )
            }
        })

        return withTimeout(15_000) {
            val info = connectionDeferred!!.await()

            if (info.groupFormed) {
                if (info.isGroupOwner) {
                    // We're the group owner — wait for client to connect to our server socket
                    val clientSocket = serverSocket?.accept()
                        ?: throw TransportException("Server socket accept failed")
                    WifiDirectConnection(peer, clientSocket)
                } else {
                    // We're a client — connect to the group owner
                    val socket = Socket()
                    socket.connect(
                        InetSocketAddress(
                            info.groupOwnerAddress,
                            Constants.WIFI_DIRECT_PORT
                        ),
                        5000
                    )
                    WifiDirectConnection(peer, socket)
                }
            } else {
                throw TransportException("Wi-Fi Direct group not formed")
            }
        }
    }

    override fun updateDutyCycle(batteryPercent: Int, isCharging: Boolean) {
        // Wi-Fi Direct doesn't need aggressive duty cycling — it's only
        // activated on demand when BLE detects a large sync is needed
    }

    private fun startServerSocket() {
        scope.launch {
            try {
                serverSocket = ServerSocket(Constants.WIFI_DIRECT_PORT)
                Log.d(TAG, "Server socket listening on port ${Constants.WIFI_DIRECT_PORT}")

                while (isStarted) {
                    try {
                        val clientSocket = serverSocket?.accept() ?: break
                        val peer = TransportPeer(
                            address = clientSocket.inetAddress.hostAddress ?: "unknown",
                            transportType = TransportType.WIFI_DIRECT
                        )
                        val connection = WifiDirectConnection(peer, clientSocket)
                        _incomingConnections.trySend(connection)
                    } catch (e: Exception) {
                        if (isStarted) Log.e(TAG, "Error accepting connection", e)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Server socket error", e)
            }
        }
    }

    private inner class WifiDirectBroadcastReceiver : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    wifiP2pManager?.requestPeers(channel) { peerList ->
                        val peers = peerList.deviceList.map { device ->
                            TransportPeer(
                                address = device.deviceAddress,
                                name = device.deviceName,
                                transportType = TransportType.WIFI_DIRECT
                            )
                        }
                        _discoveredPeers.value = peers
                    }
                }

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    wifiP2pManager?.requestConnectionInfo(channel) { info ->
                        connectionDeferred?.complete(info)
                    }
                }
            }
        }
    }
}
