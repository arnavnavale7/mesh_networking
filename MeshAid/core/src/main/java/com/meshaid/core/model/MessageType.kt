package com.meshaid.core.model

/**
 * Types of messages that can be sent through the mesh network.
 * Each type has different routing and encryption behavior.
 */
enum class MessageType(val value: Int) {
    /** Encrypted 1:1 or group chat message */
    CHAT(0),

    /** Signed but unencrypted SOS broadcast with GPS coordinates */
    SOS(1),

    /** "I'm safe" status check-in, propagates through mesh */
    CHECKIN(2),

    /** Public community bulletin post (shelter, water, road status) */
    BULLETIN(3),

    /** Acknowledgment referencing an original message ID */
    ACK(4);

    companion object {
        fun fromValue(value: Int): MessageType =
            entries.first { it.value == value }
    }
}
