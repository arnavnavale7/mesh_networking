package com.meshaid.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.meshaid.core.database.entity.PeerEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for managing [PeerEntity] instances in the local database.
 *
 * Provides query and transaction definitions to insert/update peers, find peers by unique
 * cryptographic fingerprint, stream known peers ordered by activity, modify display names,
 * and track counts of discovered devices.
 */
@Dao
interface PeerDao {

    /**
     * Insert or update a peer entry.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(peer: PeerEntity)

    /**
     * Get a peer by fingerprint.
     */
    @Query("SELECT * FROM peers WHERE fingerprint = :fingerprint")
    suspend fun getByFingerprint(fingerprint: String): PeerEntity?

    /**
     * Get all known peers, ordered by most recently seen.
     */
    @Query("SELECT * FROM peers ORDER BY last_seen_at DESC")
    fun getAllPeers(): Flow<List<PeerEntity>>

    /**
     * Update the last seen timestamp for a peer.
     */
    @Query("UPDATE peers SET last_seen_at = :timestamp WHERE fingerprint = :fingerprint")
    suspend fun updateLastSeen(fingerprint: String, timestamp: Long)

    /**
     * Update the display name for a peer.
     */
    @Query("UPDATE peers SET display_name = :name WHERE fingerprint = :fingerprint")
    suspend fun updateDisplayName(fingerprint: String, name: String)

    /**
     * Delete all peers (for testing/reset).
     */
    @Query("DELETE FROM peers")
    suspend fun deleteAll()

    /**
     * Get the number of known peers.
     */
    @Query("SELECT COUNT(*) FROM peers")
    suspend fun getCount(): Int
}
