package com.meshaid.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for caching known peer information.
 * Tracks peers we've encountered on the mesh for display
 * and reconnection purposes.
 */
@Entity(tableName = "peers")
data class PeerEntity(
    /** Public key fingerprint — unique device identity */
    @PrimaryKey
    @ColumnInfo(name = "fingerprint")
    val fingerprint: String,

    /** User-chosen display name */
    @ColumnInfo(name = "display_name")
    val displayName: String,

    /** Full public key bytes (X.509 encoded) */
    @ColumnInfo(name = "public_key", typeAffinity = ColumnInfo.BLOB)
    val publicKey: ByteArray,

    /** How this peer was last connected (BLE, WIFI_DIRECT, etc.) */
    @ColumnInfo(name = "connection_type")
    val connectionType: String,

    /** Unix ms when we last communicated with this peer */
    @ColumnInfo(name = "last_seen_at")
    val lastSeenAt: Long,

    /** Unix ms when we first encountered this peer */
    @ColumnInfo(name = "first_seen_at")
    val firstSeenAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PeerEntity) return false
        return fingerprint == other.fingerprint
    }

    override fun hashCode(): Int = fingerprint.hashCode()
}
