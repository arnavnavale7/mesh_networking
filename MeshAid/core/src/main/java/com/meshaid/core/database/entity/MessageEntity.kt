package com.meshaid.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room database entity representing a single message packet in the local store-carry-forward queue.
 *
 * Indexed by multiple columns including priority/createdAt (for swift prioritization routing) and
 * expiresAt (for scheduled message pruning of expired TTL packets).
 */
@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["priority", "created_at"]),
        Index(value = ["expires_at"]),
        Index(value = ["destination"]),
        Index(value = ["type"])
    ]
)
data class MessageEntity(
    /** Globally unique message ID (SHA-256 hash) */
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    /** Message type (ordinal of MessageType) */
    @ColumnInfo(name = "type")
    val type: Int,

    /** Priority: 0=SOS .. 3=general */
    @ColumnInfo(name = "priority")
    val priority: Int,

    /** Remaining hop TTL */
    @ColumnInfo(name = "ttl_hops")
    val ttlHops: Int,

    /** Unix ms when originator created this message */
    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    /** Unix ms wall-clock expiry */
    @ColumnInfo(name = "expires_at")
    val expiresAt: Long,

    /** Sender's public key (X.509 encoded) */
    @ColumnInfo(name = "sender_pub_key", typeAffinity = ColumnInfo.BLOB)
    val senderPubKey: ByteArray,

    /** Recipient fingerprint, group ID, or null for broadcasts */
    @ColumnInfo(name = "destination")
    val destination: String?,

    /** Signature bytes */
    @ColumnInfo(name = "signature", typeAffinity = ColumnInfo.BLOB)
    val signature: ByteArray,

    /** Message payload (text bytes for MVP) */
    @ColumnInfo(name = "payload", typeAffinity = ColumnInfo.BLOB)
    val payload: ByteArray,

    /** Whether this message has been delivered to the local app layer */
    @ColumnInfo(name = "delivered_locally", defaultValue = "0")
    val deliveredLocally: Boolean = false,

    /** Unix ms when this message was received/stored locally */
    @ColumnInfo(name = "stored_at")
    val storedAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MessageEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}
