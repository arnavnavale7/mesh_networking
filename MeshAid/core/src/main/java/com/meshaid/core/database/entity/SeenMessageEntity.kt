package com.meshaid.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for the deduplication cache.
 * Tracks recently-seen message IDs to avoid re-processing messages
 * we've already handled. Entries are periodically purged based on
 * [firstSeenAt] + retention window.
 */
@Entity(
    tableName = "seen_messages",
    indices = [
        Index(value = ["first_seen_at"])
    ]
)
data class SeenMessageEntity(
    /** The message ID that was seen */
    @PrimaryKey
    @ColumnInfo(name = "message_id")
    val messageId: String,

    /** Unix ms when we first encountered this message */
    @ColumnInfo(name = "first_seen_at")
    val firstSeenAt: Long = System.currentTimeMillis()
)
