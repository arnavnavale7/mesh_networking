package com.meshaid.mesh.sync

import android.util.Log
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.SeenMessageDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.database.entity.SeenMessageEntity
import com.meshaid.core.model.MessageEnvelope
import com.meshaid.core.util.Constants
import com.meshaid.transport.api.TransportConnection
import com.meshaid.transport.ble.BleConstants
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf

/**
 * Implements the manifest-diff sync protocol between two devices.
 *
 * Protocol steps (from the spec):
 * 1. Manifest exchange — each device sends a Bloom filter of its message IDs
 * 2. Diff — each device computes what the peer is missing
 * 3. Prioritized transfer — sort by priority then age, transfer until
 *    connection drops or budget is exhausted
 *
 * This runs independently for every pairwise encounter — no global
 * coordination needed. Each encounter is a fully self-contained sync.
 */
class SyncEngine(
    private val messageDao: MessageDao,
    private val seenMessageDao: SeenMessageDao,
    private val cryptoManager: CryptoManager
) {
    companion object {
        private const val TAG = "SyncEngine"
    }

    /**
     * Execute the full sync protocol over an established connection.
     *
     * @param connection Active transport connection to the peer
     * @param onMessageReceived Callback for each new message received during sync
     * @return Number of messages exchanged (sent + received)
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun performSync(
        connection: TransportConnection,
        onMessageReceived: suspend (MessageEnvelope) -> Unit
    ): Int {
        var exchangeCount = 0

        try {
            // --- Step 1: Build and exchange manifests ---
            Log.d(TAG, "Starting sync with ${connection.peer.address}")

            // Build our Bloom filter from all held message IDs
            val allIds = messageDao.getAllIds()
            val ourFilter = BloomFilter()
            allIds.forEach { ourFilter.add(it) }

            // Send our filter to the peer (prefixed with SYNC_MANIFEST frame type)
            val filterBytes = ourFilter.toByteArray()
            val framedFilter = byteArrayOf(BleConstants.FrameType.SYNC_MANIFEST) + filterBytes
            connection.send(framedFilter)
            Log.d(TAG, "Sent manifest (${allIds.size} messages, " +
                "${filterBytes.size} bytes, FPR=${ourFilter.estimatedFalsePositiveRate()})")

            // Receive peer's filter
            val peerFilterData = receiveWithTimeout(connection)
                ?: return 0
            val peerFilterRaw = if (peerFilterData.isNotEmpty() && peerFilterData[0] == BleConstants.FrameType.SYNC_MANIFEST) {
                peerFilterData.copyOfRange(1, peerFilterData.size)
            } else {
                peerFilterData
            }
            val peerFilter = BloomFilter.fromByteArray(peerFilterRaw)
            Log.d(TAG, "Received peer's manifest")

            // --- Step 2: Compute diff ---
            // What does the peer have that we DON'T? → our pull list
            // We can't know their exact IDs from the filter, so we send
            // a list of our IDs that ARE in their filter (they probably have them)
            // and they compute the diff on their side.

            // Instead: the peer's filter tells us what THEY have.
            // Our IDs NOT in peer's filter = messages we have that they DON'T → push list
            val pushList = peerFilter.computeMissing(allIds)
            Log.d(TAG, "Diff computed: ${pushList.size} messages to push")

            // --- Step 3: Prioritized transfer ---
            // Get full message entities for the push list, sorted by priority then age
            val messagesToPush = pushList.mapNotNull { id ->
                messageDao.getById(id)
            }.sortedWith(
                compareBy<MessageEntity> { it.priority }
                    .thenBy { it.createdAt }
            )

            // Send messages to peer within budget
            var bytesSent = 0
            for (entity in messagesToPush) {
                if (bytesSent >= Constants.SYNC_DATA_BUDGET_BYTES) {
                    Log.d(TAG, "Data budget exhausted")
                    break
                }

                if (!connection.isConnected) {
                    Log.d(TAG, "Connection lost during transfer")
                    break
                }

                val envelope = entityToEnvelope(entity)
                val envelopeBytes = ProtoBuf.encodeToByteArray(
                    MessageEnvelope.serializer(), envelope
                )
                val framedMessage = byteArrayOf(BleConstants.FrameType.MESSAGE) + envelopeBytes

                connection.send(framedMessage)
                bytesSent += framedMessage.size
                exchangeCount++
            }

            Log.d(TAG, "Pushed $exchangeCount messages ($bytesSent bytes)")

            // --- Receive messages from peer ---
            // The peer is doing the same diff+push in parallel.
            // Receive messages until the peer signals completion or connection closes.
            val receiveJob = kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.IO
            ).launch {
                try {
                    connection.receive().collect { data ->
                        try {
                            if (data.isEmpty()) return@collect
                            val rawData = if (data[0] == BleConstants.FrameType.MESSAGE || data[0] == BleConstants.FrameType.ACK) {
                                data.copyOfRange(1, data.size)
                            } else {
                                data
                            }
                            val envelope = ProtoBuf.decodeFromByteArray(
                                MessageEnvelope.serializer(), rawData
                            )

                            // Verify signature
                            val isValid = cryptoManager.verify(
                                envelope.id,
                                envelope.type,
                                envelope.payload,
                                envelope.signature,
                                envelope.senderPubKey
                            )

                            if (!isValid) {
                                Log.w(TAG, "Discarding message with invalid signature: ${envelope.id}")
                                return@collect
                            }

                            // Check dedup
                            if (seenMessageDao.hasBeenSeen(envelope.id)) {
                                return@collect
                            }

                            // Mark as seen
                            seenMessageDao.markSeen(SeenMessageEntity(envelope.id))

                            // Process the message
                            onMessageReceived(envelope)
                            exchangeCount++
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to process received message", e)
                        }
                    }
                } catch (e: Exception) {
                    // Connection closed or error — normal end of sync
                    Log.d(TAG, "Receive ended: ${e.message}")
                }
            }

            // Wait a short time for incoming messages, then wrap up
            kotlinx.coroutines.delay(5000)
            receiveJob.cancel()

            Log.d(TAG, "Sync complete: $exchangeCount messages exchanged")

        } catch (e: Exception) {
            Log.e(TAG, "Sync failed", e)
        }

        return exchangeCount
    }

    /**
     * Receive data from a connection with a timeout.
     */
    private suspend fun receiveWithTimeout(
        connection: TransportConnection,
        timeoutMs: Long = 10_000
    ): ByteArray? {
        return try {
            kotlinx.coroutines.withTimeout(timeoutMs) {
                connection.receive().first()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Receive timed out or failed: ${e.message}")
            null
        }
    }

    /**
     * Convert a Room entity to a MessageEnvelope for wire transfer.
     */
    private fun entityToEnvelope(entity: MessageEntity): MessageEnvelope {
        return MessageEnvelope(
            id = entity.id,
            type = entity.type,
            priority = entity.priority,
            ttlHops = entity.ttlHops,
            createdAt = entity.createdAt,
            expiresAt = entity.expiresAt,
            senderPubKey = entity.senderPubKey,
            destination = entity.destination,
            signature = entity.signature,
            payload = entity.payload
        )
    }

    /**
     * Convert a MessageEnvelope to a Room entity for storage.
     */
    fun envelopeToEntity(
        envelope: MessageEnvelope,
        deliveredLocally: Boolean = false
    ): MessageEntity {
        return MessageEntity(
            id = envelope.id,
            type = envelope.type,
            priority = envelope.priority,
            ttlHops = envelope.ttlHops,
            createdAt = envelope.createdAt,
            expiresAt = envelope.expiresAt,
            senderPubKey = envelope.senderPubKey,
            destination = envelope.destination,
            signature = envelope.signature,
            payload = envelope.payload,
            deliveredLocally = deliveredLocally
        )
    }

    /**
     * Serialize a MessageEnvelope to bytes for direct wire transfer.
     * Used by MeshRouter for direct-send to connected peers outside
     * of the full sync protocol.
     */
    @OptIn(ExperimentalSerializationApi::class)
    fun serializeEnvelope(envelope: MessageEnvelope): ByteArray {
        return ProtoBuf.encodeToByteArray(MessageEnvelope.serializer(), envelope)
    }

    /**
     * Deserialize bytes back to a MessageEnvelope.
     * Used by MeshRouter for processing directly-received messages.
     */
    @OptIn(ExperimentalSerializationApi::class)
    fun deserializeEnvelope(data: ByteArray): MessageEnvelope {
        return ProtoBuf.decodeFromByteArray(MessageEnvelope.serializer(), data)
    }
}
