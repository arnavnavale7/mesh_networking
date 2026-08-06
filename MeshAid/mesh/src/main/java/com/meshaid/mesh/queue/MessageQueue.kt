package com.meshaid.mesh.queue

import android.util.Log
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.SeenMessageDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * A priority-ordered message queue backed by the local Room database.
 *
 * Coordinates Store-Carry-Forward operations including priority sorting (pushing SOS packets
 * first), regular background queue maintenance loops to prune expired data packets, size-capped
 * eviction policies that preserve SOS messages, and seen-message deduplication updates.
 */
class MessageQueue(
    private val messageDao: MessageDao,
    private val seenMessageDao: SeenMessageDao
) {
    companion object {
        private const val TAG = "MessageQueue"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var maintenanceJob: Job? = null

    /**
     * Start the continuous queue maintenance loop.
     * Runs periodically to:
     * - Purge messages past their expires_at
     * - Evict lowest-priority/oldest when over capacity
     * - Clean up the dedup cache
     */
    fun startMaintenance() {
        maintenanceJob?.cancel()
        maintenanceJob = scope.launch {
            while (isActive) {
                try {
                    performMaintenance()
                } catch (e: Exception) {
                    Log.e(TAG, "Maintenance error", e)
                }
                delay(Constants.QUEUE_MAINTENANCE_INTERVAL_MS)
            }
        }
    }

    fun stopMaintenance() {
        maintenanceJob?.cancel()
    }

    /**
     * Insert a message into the queue.
     * Checks capacity and evicts if necessary before inserting.
     */
    suspend fun enqueue(message: MessageEntity) {
        // Check if already expired
        if (message.expiresAt < System.currentTimeMillis()) {
            Log.d(TAG, "Dropping expired message: ${message.id}")
            return
        }

        // Check if we already have this message
        if (messageDao.exists(message.id)) {
            return
        }

        // Insert the message
        messageDao.insert(message)

        // Check capacity
        val size = messageDao.getQueueSize()
        if (size > Constants.MAX_QUEUE_SIZE) {
            val excess = size - Constants.MAX_QUEUE_SIZE
            val evicted = messageDao.evictLowestPriority(excess)
            Log.d(TAG, "Queue over capacity: evicted $evicted messages")
        }
    }

    /**
     * Get all messages ordered by priority for sync transfer.
     */
    suspend fun getMessagesForSync(): List<MessageEntity> {
        return messageDao.getAllByPriority()
    }

    /**
     * Get all message IDs for building the Bloom filter.
     */
    suspend fun getAllMessageIds(): List<String> {
        return messageDao.getAllIds()
    }

    /**
     * Get the current queue size.
     */
    suspend fun getQueueSize(): Int {
        return messageDao.getQueueSize()
    }

    /**
     * Run one maintenance cycle.
     */
    private suspend fun performMaintenance() {
        val now = System.currentTimeMillis()

        // 1. Purge expired messages
        val purged = messageDao.purgeExpired(now)
        if (purged > 0) {
            Log.d(TAG, "Purged $purged expired messages")
        }

        // 2. Purge old dedup cache entries
        val dedupCutoff = now - Constants.DEDUP_CACHE_RETENTION_MS
        val dedupPurged = seenMessageDao.purgeOlderThan(dedupCutoff)
        if (dedupPurged > 0) {
            Log.d(TAG, "Purged $dedupPurged dedup cache entries")
        }

        // 3. Evict if over capacity
        val size = messageDao.getQueueSize()
        if (size > Constants.MAX_QUEUE_SIZE) {
            val excess = size - Constants.MAX_QUEUE_SIZE
            val evicted = messageDao.evictLowestPriority(excess)
            Log.d(TAG, "Capacity eviction: removed $evicted messages (queue was $size)")
        }
    }
}
