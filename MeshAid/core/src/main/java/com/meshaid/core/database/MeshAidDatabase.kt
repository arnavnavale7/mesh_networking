package com.meshaid.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.meshaid.core.database.dao.MessageDao
import com.meshaid.core.database.dao.PeerDao
import com.meshaid.core.database.dao.SeenMessageDao
import com.meshaid.core.database.entity.MessageEntity
import com.meshaid.core.database.entity.PeerEntity
import com.meshaid.core.database.entity.SeenMessageEntity

/**
 * Room database for MeshAid local storage.
 *
 * Contains three tables:
 * - messages: the store-carry-forward message queue
 * - seen_messages: deduplication cache
 * - peers: known peer device cache
 */
@Database(
    entities = [
        MessageEntity::class,
        SeenMessageEntity::class,
        PeerEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MeshAidDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun seenMessageDao(): SeenMessageDao
    abstract fun peerDao(): PeerDao

    companion object {
        const val DATABASE_NAME = "meshaid_db"
    }
}
