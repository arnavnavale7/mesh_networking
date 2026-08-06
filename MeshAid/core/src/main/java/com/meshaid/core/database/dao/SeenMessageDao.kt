package com.meshaid.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.meshaid.core.database.entity.SeenMessageEntity

/**
 * Data Access Object (DAO) for managing [SeenMessageEntity] entries.
 *
 * Keeps track of all message IDs ever received or processed by the local device. This ledger
 * is critical for preventing duplicate processing of flooded messages and for populating the Bloom
 * Filter during synchronization handshakes.
 */
@Dao
interface SeenMessageDao {

    /**
     * Record that we've seen a message ID.
     * Uses IGNORE to avoid overwriting the original firstSeenAt timestamp.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markSeen(entry: SeenMessageEntity)

    /**
     * Check if a message ID has been seen before.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM seen_messages WHERE message_id = :messageId)")
    suspend fun hasBeenSeen(messageId: String): Boolean

    /**
     * Purge entries older than the retention window.
     * Should be called periodically to keep the cache from growing unbounded.
     */
    @Query("DELETE FROM seen_messages WHERE first_seen_at < :cutoff")
    suspend fun purgeOlderThan(cutoff: Long): Int

    /**
     * Get the total number of entries in the dedup cache.
     */
    @Query("SELECT COUNT(*) FROM seen_messages")
    suspend fun getCount(): Int

    /**
     * Delete all entries (for testing/reset).
     */
    @Query("DELETE FROM seen_messages")
    suspend fun deleteAll()
}
