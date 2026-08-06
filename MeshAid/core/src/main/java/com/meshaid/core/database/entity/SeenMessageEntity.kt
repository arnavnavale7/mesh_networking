package com.meshaid.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room database entity storing a historical record of recently encountered message IDs.
 *
 * This index is essential for preventing redundant packet forwarding loops (broadcast storms) and
 * for generating accurate Bloom Filter summaries when peers connect. Entries are periodically
 * pruned based on [firstSeenAt] to bound database size.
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
