package com.meshaid.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * The core message envelope used for all mesh communication.
 *
 * Every message — chat, SOS, check-in, bulletin, ACK — uses this envelope.
 * Two separate expiry mechanisms:
 * - [ttlHops] bounds how far a message spreads (decremented at each relay)
 * - [expiresAt] bounds how long it lingers in any device's queue (wall-clock)
 *
 * The [id] is computed as SHA-256(senderPubKey + timestamp + nonce) by the originator
 * and is globally unique.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class MessageEnvelope(
    /** Globally unique ID: hash of (sender_pubkey + timestamp + nonce) */
    @ProtoNumber(1)
    val id: String,

    /** Message type determines routing and encryption behavior */
    @ProtoNumber(2)
    val type: Int,

    /** Priority: 0=SOS (highest) .. 3=general (lowest) */
    @ProtoNumber(3)
    val priority: Int,

    /** Hop TTL — decremented by 1 at every relay device; dropped at 0 */
    @ProtoNumber(4)
    val ttlHops: Int,

    /** Unix ms when the originator created this message (never changed) */
    @ProtoNumber(5)
    val createdAt: Long,

    /** Unix ms wall-clock expiry, independent of hop count */
    @ProtoNumber(6)
    val expiresAt: Long,

    /** Originator's public key bytes (ECDSA P-256) */
    @ProtoNumber(7)
    val senderPubKey: ByteArray,

    /**
     * Recipient public key fingerprint for 1:1 messages,
     * group ID for group messages, null for broadcasts (SOS, BULLETIN).
     */
    @ProtoNumber(8)
    val destination: String? = null,

    /** Signature over (id + type + payload) by sender's private key */
    @ProtoNumber(9)
    val signature: ByteArray,

    /**
     * Message payload.
     * Encrypted for CHAT/CHECKIN with a destination (Phase 2).
     * Plaintext for SOS/BULLETIN — must be readable by any device.
     */
    @ProtoNumber(10)
    val payload: ByteArray
) {
    /** The message type as an enum */
    val messageType: MessageType get() = MessageType.fromValue(type)

    /** Whether this message has expired by wall-clock time */
    fun isExpired(): Boolean = System.currentTimeMillis() >= expiresAt

    /** Whether this message has exhausted its hop TTL */
    fun isHopExhausted(): Boolean = ttlHops <= 0

    /** Whether this is a broadcast message (no specific destination) */
    fun isBroadcast(): Boolean = destination == null

    /** Create a copy with decremented TTL for forwarding */
    fun decrementTtl(): MessageEnvelope = copy(ttlHops = ttlHops - 1)

    /** Payload as UTF-8 string (for text messages) */
    fun payloadText(): String = payload.decodeToString()

    // ByteArray fields need manual equals/hashCode
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MessageEnvelope) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String =
        "MessageEnvelope(id=${id.take(8)}…, type=${messageType.name}, " +
            "priority=$priority, ttl=$ttlHops, dest=${destination?.take(8) ?: "broadcast"})"
}
