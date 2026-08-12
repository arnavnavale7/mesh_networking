package com.meshaid.mesh.routing

import android.util.Log
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.dao.SeenMessageDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.database.entity.PeerEntity
import com.meshaid.core.database.entity.SeenMessageEntity
import com.meshaid.core.model.ConnectionType
import com.meshaid.core.model.MessageEnvelope
import com.meshaid.core.model.MessagePriority
import com.meshaid.core.model.MessageType
import com.meshaid.core.util.Constants
import com.meshaid.mesh.queue.MessageQueue
import com.meshaid.mesh.sync.SyncEngine
import com.meshaid.transport.api.Transport
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.api.TransportPeer
import com.meshaid.transport.ble.BleConstants
import com.meshaid.transport.ble.BleTransport
import com.meshaid.transport.ble.PeerIdentifiedEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * The core mesh routing orchestrator implementing the flooding/gossip propagation protocols.
 *
 * Coordinates BLE and Wi-Fi Direct transports, processes incoming and outgoing message flows,
 * handles cryptographic signature verification, enforces de-duplication checks, triggers
 * synchronization routines on new peer discoveries, and forwards SOS/emergency broadcasts.
 *
 * Phase 2 additions:
 * - Direct send: messages to currently-connected peers are sent immediately
 * - Identity-aware peer tracking: listens for BleTransport identity exchange events
 * - Delivery status tracking: tracks message states (QUEUED → SENT → DELIVERED → ACK)
 */
class MeshRouter(
    private val messageDao: MessageDao,
    private val seenMessageDao: SeenMessageDao,
    private val peerDao: PeerDao,
    private val messageQueue: MessageQueue,
    private val syncEngine: SyncEngine,
    private val cryptoManager: CryptoManager,
    private val transports: List<Transport>
) {
    companion object {
        private const val TAG = "MeshRouter"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val syncMutex = Mutex()

    // Set of peer addresses currently being synced to avoid concurrent syncs
    private val activeSyncs = mutableSetOf<String>()
    
    // Map of peer address to last sync attempt timestamp (for backoff)
    private val lastSyncAttempt = mutableMapOf<String, Long>()

    // Emits messages that are addressed to this device (for UI delivery)
    private val _localMessages = MutableSharedFlow<MessageEnvelope>(extraBufferCapacity = 64)
    val localMessages: SharedFlow<MessageEnvelope> = _localMessages.asSharedFlow()

    // Emits SOS beacons received from any device (for map display)
    private val _sosBeacons = MutableSharedFlow<MessageEnvelope>(extraBufferCapacity = 16)
    val sosBeacons: SharedFlow<MessageEnvelope> = _sosBeacons.asSharedFlow()

    // --- Phase 2: Delivery status tracking ---

    /** Emitted when a message's delivery status changes */
    private val _deliveryUpdates = MutableSharedFlow<DeliveryStatusUpdate>(extraBufferCapacity = 64)
    val deliveryUpdates: SharedFlow<DeliveryStatusUpdate> = _deliveryUpdates.asSharedFlow()

    /** Map of message ID → current delivery status */
    private val _messageStatuses = MutableStateFlow<Map<String, DeliveryStatus>>(emptyMap())
    val messageStatuses: StateFlow<Map<String, DeliveryStatus>> = _messageStatuses.asStateFlow()

    /** Get the BleTransport instance if available (for connection pool access) */
    private val bleTransport: BleTransport?
        get() = transports.filterIsInstance<BleTransport>().firstOrNull()

    /**
     * Start the router — begin listening for peer discoveries and
     * incoming connections on all transports.
     */
    fun start() {
        messageQueue.startMaintenance()

        for (transport in transports) {
            // Watch for newly discovered peers
            scope.launch {
                transport.discoveredPeers.collect { peers ->
                    for (peer in peers) {
                        handlePeerDiscovered(peer, transport)
                    }
                }
            }

            // Watch for incoming connections (we're the GATT server / socket server)
            scope.launch {
                transport.incomingConnections.collect { connection ->
                    handleIncomingConnection(connection)
                }
            }
        }

        // Phase 2: Listen for identity exchange completions on BleTransport
        bleTransport?.let { ble ->
            scope.launch {
                ble.onPeerIdentified.collect { event ->
                    handlePeerIdentified(event)
                }
            }
        }

        Log.d(TAG, "Mesh router started with ${transports.size} transports")
    }

    fun stop() {
        messageQueue.stopMaintenance()
    }

    /**
     * Create and enqueue a new outgoing message.
     * Signs the message and stores it for forwarding on next peer encounter.
     * If the destination peer has an active BLE connection, sends immediately.
     *
     * @param messageType Type of message (CHAT, SOS, BULLETIN, etc.)
     * @param payload Message content bytes
     * @param destination Recipient fingerprint (null for broadcast)
     * @param priority Message priority level
     * @return The created MessageEnvelope
     */
    suspend fun sendMessage(
        messageType: MessageType,
        payload: ByteArray,
        destination: String? = null,
        priority: Int = MessagePriority.GENERAL
    ): MessageEnvelope {
        val now = System.currentTimeMillis()
        val messageId = cryptoManager.generateMessageId(now)

        val expiryDuration = when (priority) {
            MessagePriority.SOS -> Constants.SOS_EXPIRY_DURATION_MS
            else -> Constants.DEFAULT_EXPIRY_DURATION_MS
        }

        val signature = cryptoManager.sign(messageId, messageType.value, payload)

        val envelope = MessageEnvelope(
            id = messageId,
            type = messageType.value,
            priority = priority,
            ttlHops = Constants.DEFAULT_TTL_HOPS,
            createdAt = now,
            expiresAt = now + expiryDuration,
            senderPubKey = cryptoManager.getPublicKeyBytes(),
            destination = destination,
            signature = signature,
            payload = payload
        )

        // Store in our queue for forwarding
        val entity = syncEngine.envelopeToEntity(envelope, deliveredLocally = true)
        messageQueue.enqueue(entity)

        // Mark as seen so we don't re-process it
        seenMessageDao.markSeen(SeenMessageEntity(envelope.id))

        // Track delivery status
        updateDeliveryStatus(envelope.id, DeliveryStatus.QUEUED)

        Log.d(TAG, "Created ${messageType.name} message: ${envelope.id.take(8)}… " +
            "dest=${destination?.take(8) ?: "broadcast"}")

        // Phase 2: Try to send directly if destination has an active connection
        if (destination != null) {
            val sentDirectly = trySendDirect(envelope, destination)
            if (sentDirectly) {
                updateDeliveryStatus(envelope.id, DeliveryStatus.SENT)
                Log.d(TAG, "Message ${envelope.id.take(8)} sent directly to $destination")
            }
        } else {
            // Broadcast: try to send to ALL connected peers
            trySendBroadcast(envelope)
            updateDeliveryStatus(envelope.id, DeliveryStatus.SENT)
        }

        return envelope
    }

    /** Map of active persistent receive jobs by peer address */
    private val activeReceiveJobs = ConcurrentHashMap<String, Job>()

    /**
     * Start a persistent receive loop for an active pooled connection.
     * Continuously collects frames and dispatches incoming messages/ACKs.
     */
    private fun startPersistentReceiveLoop(connection: TransportConnection) {
        val address = connection.peer.address
        val existingJob = activeReceiveJobs[address]
        if (existingJob?.isActive == true) return

        val job = scope.launch {
            try {
                Log.d(TAG, "Started persistent receive loop for $address")
                connection.receive().collect { frame ->
                    if (frame.isEmpty()) return@collect
                    val frameType = frame[0]
                    when (frameType) {
                        BleConstants.FrameType.MESSAGE,
                        BleConstants.FrameType.ACK -> {
                            val payload = frame.copyOfRange(1, frame.size)
                            try {
                                val envelope = syncEngine.deserializeEnvelope(payload)
                                processReceivedMessage(envelope, connection.peer)
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed to deserialize envelope from $address: ${e.message}")
                            }
                        }
                        BleConstants.FrameType.SYNC_MANIFEST -> {
                            Log.d(TAG, "Received SYNC_MANIFEST from $address on pooled connection")
                        }
                        BleConstants.FrameType.HANDSHAKE -> {
                            Log.d(TAG, "Received HANDSHAKE from $address on pooled connection")
                        }
                        else -> {
                            // Fallback in case raw protobuf arrived without frame header
                            try {
                                val envelope = syncEngine.deserializeEnvelope(frame)
                                processReceivedMessage(envelope, connection.peer)
                            } catch (e: Exception) {
                                Log.w(TAG, "Unknown frame type ($frameType) from $address")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Persistent receive loop closed for $address: ${e.message}")
            } finally {
                activeReceiveJobs.remove(address)
            }
        }
        activeReceiveJobs[address] = job
    }

    /**
     * Try to send a message directly to a connected peer via the BLE connection pool.
     * If not already connected in the pool, attempts on-demand connection to the discovered peer.
     * Returns true if the message was sent successfully.
     */
    private suspend fun trySendDirect(
        envelope: MessageEnvelope,
        destinationFingerprint: String
    ): Boolean {
        val ble = bleTransport ?: return false

        // 1. Check if we already have an active pooled connection for this fingerprint or MAC
        var targetConnection: TransportConnection? = null
        val activeConnections = ble.getActiveConnections()
        for ((address, connection) in activeConnections) {
            val peerFingerprint = ble.getVerifiedFingerprint(address)
            if (peerFingerprint == destinationFingerprint || address.equals(destinationFingerprint, ignoreCase = true)) {
                if (connection.isConnected) {
                    targetConnection = connection
                    break
                }
            }
        }

        // 2. If not already pooled, try on-demand connection to discovered peer
        if (targetConnection == null) {
            val targetPeer = ble.findDiscoveredPeer(destinationFingerprint)
            if (targetPeer != null) {
                try {
                    Log.d(TAG, "Attempting on-demand connect to target peer: ${targetPeer.address}")
                    val newConn = ble.connect(targetPeer)
                    if (newConn.isConnected) {
                        targetConnection = newConn
                        startPersistentReceiveLoop(newConn)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "On-demand connect failed to ${targetPeer.address}: ${e.message}")
                }
            }
        }

        val connection = targetConnection ?: return false

        return try {
            val serialized = syncEngine.serializeEnvelope(envelope)
            val frameType = if (envelope.messageType == MessageType.ACK) {
                BleConstants.FrameType.ACK
            } else {
                BleConstants.FrameType.MESSAGE
            }
            val framed = frameMessage(serialized, frameType)
            connection.send(framed)
            Log.d(TAG, "Direct sent message ${envelope.id.take(8)} (${envelope.messageType.name}) to ${connection.peer.address}")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Direct send failed to ${connection.peer.address}: ${e.message}")
            false
        }
    }

    /**
     * Broadcast a message to all connected peers.
     */
    private suspend fun trySendBroadcast(envelope: MessageEnvelope) {
        val ble = bleTransport ?: return
        val activeConnections = ble.getActiveConnections()

        val serialized = syncEngine.serializeEnvelope(envelope)
        val framed = frameMessage(serialized, BleConstants.FrameType.MESSAGE)

        for ((address, connection) in activeConnections) {
            try {
                connection.send(framed)
                Log.d(TAG, "Broadcast message ${envelope.id.take(8)} to $address")
            } catch (e: Exception) {
                Log.w(TAG, "Broadcast send failed to $address: ${e.message}")
            }
        }
    }

    /**
     * Handle a newly verified peer from identity exchange.
     * Updates the peer database with verified identity and triggers sync.
     */
    private fun handlePeerIdentified(event: PeerIdentifiedEvent) {
        startPersistentReceiveLoop(event.connection)

        scope.launch {
            Log.d(TAG, "Peer identified: ${event.displayName} (${event.fingerprint.take(8)}) " +
                "at ${event.peerAddress}")

            // Update peer database with verified identity
            val existing = peerDao.getByFingerprint(event.fingerprint)
            if (existing != null) {
                peerDao.updateLastSeen(event.fingerprint, System.currentTimeMillis())
                if (existing.displayName != event.displayName) {
                    // Update display name if it changed
                    peerDao.upsert(existing.copy(
                        displayName = event.displayName,
                        lastSeenAt = System.currentTimeMillis()
                    ))
                }
            } else {
                peerDao.upsert(
                    PeerEntity(
                        fingerprint = event.fingerprint,
                        displayName = event.displayName,
                        publicKey = event.publicKey,
                        connectionType = "BLE",
                        lastSeenAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    /**
     * Handle a newly discovered peer — initiate sync if not recently synced.
     */
    private fun handlePeerDiscovered(peer: TransportPeer, transport: Transport) {
        val now = System.currentTimeMillis()

        scope.launch {
            syncMutex.withLock {
                if (activeSyncs.contains(peer.address)) return@launch
                // Wait at least 10 seconds between connection attempts to avoid GATT error 133/257
                val lastAttempt = lastSyncAttempt[peer.address] ?: 0L
                if (now - lastAttempt < 10_000) return@launch
                
                activeSyncs.add(peer.address)
                lastSyncAttempt[peer.address] = now
            }

            try {
                Log.d(TAG, "Connecting to discovered peer: ${peer.address}")
                val connection = transport.connect(peer)

                // Start persistent receive loop immediately on connected link
                startPersistentReceiveLoop(connection)

                try {
                    val exchanged = syncEngine.performSync(connection) { envelope ->
                        processReceivedMessage(envelope, peer)
                    }

                    if (exchanged > 0) {
                        Log.d(TAG, "Sync complete with ${peer.address}: $exchanged messages")
                    }
                } finally {
                    // Don't close pooled connections — they stay alive for direct messaging
                    if (transport !is BleTransport) {
                        connection.close()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Sync failed with ${peer.address}: ${e.message}")
            } finally {
                syncMutex.withLock {
                    activeSyncs.remove(peer.address)
                }
            }
        }
    }

    /**
     * Handle an incoming connection from a peer (we're the GATT server).
     */
    private fun handleIncomingConnection(connection: TransportConnection) {
        startPersistentReceiveLoop(connection)

        scope.launch {
            try {
                Log.d(TAG, "Incoming connection from ${connection.peer.address}")

                val exchanged = syncEngine.performSync(connection) { envelope ->
                    processReceivedMessage(envelope, connection.peer)
                }

                Log.d(TAG, "Incoming sync complete: $exchanged messages")
            } catch (e: Exception) {
                Log.w(TAG, "Incoming sync failed: ${e.message}")
            }
            // Don't close — connection pool manages lifecycle
        }
    }

    /**
     * Process a message received from the mesh.
     * Implements Step 5 from the spec:
     * 1. Verify signature — discard if invalid
     * 2. Check dedup cache — discard if already seen
     * 3. If addressed to us or broadcast: deliver to app layer
     * 4. Decrement TTL, drop if exhausted or expired
     * 5. Otherwise: store in queue for forwarding
     */
    private suspend fun processReceivedMessage(
        envelope: MessageEnvelope,
        fromPeer: TransportPeer
    ) {
        // 1. Verify signature
        val isValid = cryptoManager.verify(
            envelope.id, envelope.type, envelope.payload,
            envelope.signature, envelope.senderPubKey
        )
        if (!isValid) {
            Log.w(TAG, "Dropping message with invalid signature: ${envelope.id.take(8)}")
            return
        }

        // 2. Check dedup
        if (seenMessageDao.hasBeenSeen(envelope.id)) {
            return
        }
        seenMessageDao.markSeen(SeenMessageEntity(envelope.id))

        val myFingerprint = cryptoManager.getOwnFingerprint()
        val isForMe = envelope.destination == myFingerprint
        val isBroadcast = envelope.isBroadcast()

        // 3. Deliver to app layer if addressed to us or broadcast
        if (isForMe || isBroadcast) {
            val entity = syncEngine.envelopeToEntity(envelope, deliveredLocally = true)
            messageDao.insert(entity)
            _localMessages.tryEmit(envelope)

            // SOS messages get special handling — emit on the SOS channel too
            if (envelope.messageType == MessageType.SOS) {
                _sosBeacons.tryEmit(envelope)
            }

            // Generate ACK for direct chat messages
            if (isForMe && envelope.messageType == MessageType.CHAT) {
                generateAck(envelope)
            }

            // Handle incoming ACKs — update delivery status of original message
            if (isForMe && envelope.messageType == MessageType.ACK) {
                val originalMessageId = envelope.payload.decodeToString()
                updateDeliveryStatus(originalMessageId, DeliveryStatus.ACKNOWLEDGED)
                Log.d(TAG, "ACK received for message ${originalMessageId.take(8)}")
            }

            Log.d(TAG, "Delivered ${envelope.messageType.name} to local: ${envelope.id.take(8)}")
        }

        // 4. Check TTL and expiry for forwarding
        if (envelope.isExpired()) {
            Log.d(TAG, "Message expired: ${envelope.id.take(8)}")
            return
        }

        val forwarded = envelope.decrementTtl()
        if (forwarded.isHopExhausted()) {
            Log.d(TAG, "Message TTL exhausted: ${envelope.id.take(8)}")
            return
        }

        // 5. Store for forwarding (even if also delivered locally)
        val forwardEntity = syncEngine.envelopeToEntity(forwarded)
        messageQueue.enqueue(forwardEntity)

        // Update peer info
        updatePeerInfo(envelope, fromPeer)
    }

    /**
     * Generate an ACK message when a CHAT message is delivered to its destination.
     */
    private suspend fun generateAck(originalMessage: MessageEnvelope) {
        val ackPayload = originalMessage.id.toByteArray(Charsets.UTF_8)
        val senderFingerprint = cryptoManager.fingerprint(originalMessage.senderPubKey)

        sendMessage(
            messageType = MessageType.ACK,
            payload = ackPayload,
            destination = senderFingerprint,
            priority = MessagePriority.GENERAL
        )

        Log.d(TAG, "Generated ACK for message ${originalMessage.id.take(8)} " +
            "→ ${senderFingerprint.take(8)}")
    }

    /**
     * Update our peer database with info from a received message.
     */
    private suspend fun updatePeerInfo(
        envelope: MessageEnvelope,
        fromPeer: TransportPeer
    ) {
        val fingerprint = cryptoManager.fingerprint(envelope.senderPubKey)
        val existing = peerDao.getByFingerprint(fingerprint)

        if (existing != null) {
            peerDao.updateLastSeen(fingerprint, System.currentTimeMillis())
        } else {
            peerDao.upsert(
                PeerEntity(
                    fingerprint = fingerprint,
                    displayName = "Device ${fingerprint.take(6)}",
                    publicKey = envelope.senderPubKey,
                    connectionType = fromPeer.transportType.name,
                    lastSeenAt = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Frame a serialized message with the specified frame type byte prefix.
     */
    private fun frameMessage(serialized: ByteArray, frameType: Byte = BleConstants.FrameType.MESSAGE): ByteArray {
        val framed = ByteArray(1 + serialized.size)
        framed[0] = frameType
        System.arraycopy(serialized, 0, framed, 1, serialized.size)
        return framed
    }

    /**
     * Update the delivery status of a message and emit an event.
     */
    private fun updateDeliveryStatus(messageId: String, status: DeliveryStatus) {
        val current = _messageStatuses.value.toMutableMap()
        current[messageId] = status
        _messageStatuses.value = current

        _deliveryUpdates.tryEmit(DeliveryStatusUpdate(messageId, status))
    }
}

/**
 * Delivery status of an outgoing message.
 */
enum class DeliveryStatus {
    /** Message created and stored in local queue */
    QUEUED,
    /** Message sent to at least one peer over BLE */
    SENT,
    /** Message delivered to the destination device (inferred from ACK) */
    DELIVERED,
    /** Explicit ACK received from the destination */
    ACKNOWLEDGED,
    /** Send failed (connection dropped, etc.) */
    FAILED
}

/**
 * Event emitted when a message's delivery status changes.
 */
data class DeliveryStatusUpdate(
    val messageId: String,
    val status: DeliveryStatus
)
