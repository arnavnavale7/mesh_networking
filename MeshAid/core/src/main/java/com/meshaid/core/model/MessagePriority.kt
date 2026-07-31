package com.meshaid.core.model

/**
 * Message priority levels. Lower numeric value = higher priority.
 * Used for queue ordering and eviction decisions.
 *
 * Priority ordering during transfer: SOS first, then MEDICAL,
 * then CHECKIN, then GENERAL. Within same priority, older messages first.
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
