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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Core mesh router implementing the flooding/gossip protocol.
 *
 * Responsibilities:
 * - Coordinates transports (BLE, Wi-Fi Direct) for peer discovery
 * - Triggers sync when new peers are encountered
 * - Processes received messages: verify → dedup → deliver/forward
 * - Creates and signs outgoing messages
 * - Generates ACK envelopes on successful delivery
 *
 * This is the main orchestrator that ties together the transport layer,
 * sync engine, and message queue.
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

    // Emits messages that are addressed to this device (for UI delivery)
    private val _localMessages = MutableSharedFlow<MessageEnvelope>(extraBufferCapacity = 64)
    val localMessages: SharedFlow<MessageEnvelope> = _localMessages.asSharedFlow()

    // Emits SOS beacons received from any device (for map display)
    private val _sosBeacons = MutableSharedFlow<MessageEnvelope>(extraBufferCapacity = 16)
    val sosBeacons: SharedFlow<MessageEnvelope> = _sosBeacons.asSharedFlow()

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

        Log.d(TAG, "Mesh router started with ${transports.size} transports")
    }

    fun stop() {
        messageQueue.stopMaintenance()
    }

    /**
     * Create and enqueue a new outgoing message.
     * Signs the message and stores it for forwarding on next peer encounter.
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

        Log.d(TAG, "Created ${messageType.name} message: ${envelope.id.take(8)}… " +
            "dest=${destination?.take(8) ?: "broadcast"}")

        return envelope
    }

    /**
     * Handle a newly discovered peer — initiate sync if not recently synced.
     */
    private fun handlePeerDiscovered(peer: TransportPeer, transport: Transport) {
        // Skip if we're already syncing with this peer
        if (activeSyncs.contains(peer.address)) return

        scope.launch {
            syncMutex.withLock {
                if (activeSyncs.contains(peer.address)) return@launch
                activeSyncs.add(peer.address)
            }

            try {
                Log.d(TAG, "Connecting to discovered peer: ${peer.address}")
                val connection = transport.connect(peer)

                try {
                    val exchanged = syncEngine.performSync(connection) { envelope ->
                        processReceivedMessage(envelope, peer)
                    }

                    if (exchanged > 0) {
                        Log.d(TAG, "Sync complete with ${peer.address}: $exchanged messages")
                    }
                } finally {
                    connection.close()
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
        scope.launch {
            try {
                Log.d(TAG, "Incoming connection from ${connection.peer.address}")

                val exchanged = syncEngine.performSync(connection) { envelope ->
                    processReceivedMessage(envelope, connection.peer)
                }

                Log.d(TAG, "Incoming sync complete: $exchanged messages")
            } catch (e: Exception) {
                Log.w(TAG, "Incoming sync failed: ${e.message}")
            } finally {
                connection.close()
            }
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

            // Generate ACK for direct messages
            if (isForMe && envelope.messageType == MessageType.CHAT) {
                generateAck(envelope)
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
}
