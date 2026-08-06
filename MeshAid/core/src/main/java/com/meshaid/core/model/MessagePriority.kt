package com.meshaid.core.model

/**
 * Priority levels for messages stored in the local cache queues.
 *
 * Lower values translate to higher priorities. This priority ranking is evaluated when ordering
 * outbound synchronization payloads and when executing size-limit eviction routines.
 */
object MessagePriority {
    /** Highest priority — emergency distress signal, never evicted unless expired */
    const val SOS = 0

    /** Medical/urgent information */
    const val MEDICAL = 1

    /** Status check-ins */
    const val CHECKIN = 2

    /** General chat and bulletin posts — lowest priority */
    const val GENERAL = 3

    /** Returns a human-readable label for a priority value */
    fun label(priority: Int): String = when (priority) {
        SOS -> "SOS"
        MEDICAL -> "Medical"
        CHECKIN -> "Check-in"
        GENERAL -> "General"
        else -> "Unknown"
    }
}
