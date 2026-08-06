package com.meshaid.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.meshaid.core.database.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for managing [MessageEntity] instances in the local database.
 *
 * Serves as the persistence backing for the Store-Carry-Forward message queue. Allows
 * querying messages by routing priority (so that emergency signals propagate first), filtering by
 * target destination (1:1 conversations vs. global broadcasts), cleaning up expired packets, and
 * tracking local delivery statuses.
 */
@Dao
interface MessageDao {

    /**
     * Insert a message, replacing if one with the same ID already exists.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity)

    /**
     * Insert multiple messages in a batch.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<MessageEntity>)

    /**
     * Get a message by its ID.
     */
    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getById(messageId: String): MessageEntity?

    /**
     * Check if a message exists in the queue.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE id = :messageId)")
    suspend fun exists(messageId: String): Boolean

    /**
     * Get all messages ordered by priority (ascending = highest first),
     * then by created_at (ascending = oldest first within same priority).
     * This is the ordering used for prioritized transfer during sync.
     */
    @Query("SELECT * FROM messages ORDER BY priority ASC, created_at ASC")
    suspend fun getAllByPriority(): List<MessageEntity>

    /**
     * Get all message IDs currently in the queue.
     * Used to build the Bloom filter for manifest exchange.
     */
    @Query("SELECT id FROM messages")
    suspend fun getAllIds(): List<String>

    /**
     * Get messages for a specific destination (1:1 chat).
     * Ordered by creation time.
     */
    @Query("""
        SELECT * FROM messages 
        WHERE destination = :destination 
        ORDER BY created_at ASC
    """)
    fun getMessagesForDestination(destination: String): Flow<List<MessageEntity>>

    /**
     * Get all messages of a specific type (e.g., all SOS messages).
     */
    @Query("SELECT * FROM messages WHERE type = :type ORDER BY created_at DESC")
    fun getMessagesByType(type: Int): Flow<List<MessageEntity>>

    /**
     * Get messages that are addressed to this device or are broadcasts.
     * Used to show messages in the app UI.
     */
    @Query("""
        SELECT * FROM messages 
        WHERE delivered_locally = 1 
        ORDER BY created_at DESC
    """)
    fun getDeliveredMessages(): Flow<List<MessageEntity>>

    /**
     * Mark a message as delivered to the local app layer.
     */
    @Query("UPDATE messages SET delivered_locally = 1 WHERE id = :messageId")
    suspend fun markDelivered(messageId: String)

    /**
     * Delete expired messages (wall-clock expiry).
     * Returns the number of deleted messages.
     */
    @Query("DELETE FROM messages WHERE expires_at < :now")
    suspend fun purgeExpired(now: Long = System.currentTimeMillis()): Int

    /**
     * Get the current queue size.
     */
    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getQueueSize(): Int

    /**
     * Evict lowest-priority, oldest messages when the queue is over capacity.
     * Never evicts SOS messages (priority = 0) unless they're expired.
     * Deletes [count] messages, starting with lowest priority (highest number)
     * and oldest creation time.
     */
    @Query("""
        DELETE FROM messages WHERE id IN (
            SELECT id FROM messages 
            WHERE priority > 0 
            ORDER BY priority DESC, created_at ASC 
            LIMIT :count
        )
    """)
    suspend fun evictLowestPriority(count: Int): Int

    /**
     * Delete a specific message by ID.
     */
    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun delete(messageId: String)

    /**
     * Delete all messages (for testing/reset).
     */
    @Query("DELETE FROM messages")
    suspend fun deleteAll()

    /**
     * Get all chat messages between this device and a peer,
     * in both directions.
     */
    @Query("""
        SELECT * FROM messages 
        WHERE type = 0 
        AND (destination = :peerFingerprint OR destination = :ownFingerprint)
        ORDER BY created_at ASC
    """)
    fun getChatMessages(
        peerFingerprint: String,
        ownFingerprint: String
    ): Flow<List<MessageEntity>>

    /**
     * Get distinct peers we have chat history with.
     */
    @Query("""
        SELECT DISTINCT destination FROM messages 
        WHERE type = 0 AND destination IS NOT NULL
    """)
    fun getChatPeers(): Flow<List<String>>
}
