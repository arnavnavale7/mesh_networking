package com.meshaid.core.util

/**
 * Application-wide configuration parameters, timeouts, memory bounds, and protocol constants.
 *
 * Defines values for Bloom filter bits, BLE MTU, Wi-Fi Direct port bindings, queue limits,
 * battery-driven duty cycles, and TTL hops.
 */
object Constants {
    // --- Mesh Protocol ---

    /** Default TTL in hops for outgoing messages */
    const val DEFAULT_TTL_HOPS = 10

    /** Default message expiry duration: 24 hours in milliseconds */
    const val DEFAULT_EXPIRY_DURATION_MS = 24 * 60 * 60 * 1000L

    /** SOS messages get a longer expiry: 72 hours */
    const val SOS_EXPIRY_DURATION_MS = 72 * 60 * 60 * 1000L

    /** SOS re-broadcast interval in milliseconds */
    const val SOS_REBROADCAST_INTERVAL_MS = 30_000L

    /** How long to keep message IDs in the dedup cache (should exceed typical TTL window) */
    const val DEDUP_CACHE_RETENTION_MS = 48 * 60 * 60 * 1000L

    // --- Storage ---

    /** Maximum number of messages in the persistent queue */
    const val MAX_QUEUE_SIZE = 10_000

    /** Queue maintenance (expiry purge) interval */
    const val QUEUE_MAINTENANCE_INTERVAL_MS = 5 * 60 * 1000L

    // --- BLE Transport ---

    /** Custom BLE service UUID for MeshAid discovery */
    const val BLE_SERVICE_UUID = "0000AAAA-0000-1000-8000-00805F9B34FB"

    /** BLE characteristic UUID for manifest/message exchange (write) */
    const val BLE_WRITE_CHAR_UUID = "0000AAAB-0000-1000-8000-00805F9B34FB"

    /** BLE characteristic UUID for notifications (read/notify) */
    const val BLE_NOTIFY_CHAR_UUID = "0000AAAC-0000-1000-8000-00805F9B34FB"

    /** Client Characteristic Configuration Descriptor UUID */
    const val BLE_CCCD_UUID = "00002902-0000-1000-8000-00805F9B34FB"

    /** Desired BLE MTU (request max, negotiate down) */
    const val BLE_DESIRED_MTU = 517

    /** Minimum BLE MTU we can work with */
    const val BLE_MIN_MTU = 23

    // --- BLE Duty Cycling ---

    /** Scan interval when charging (aggressive) */
    const val BLE_SCAN_INTERVAL_CHARGING_MS = 5_000L

    /** Scan interval when battery > 50% */
    const val BLE_SCAN_INTERVAL_HIGH_BATTERY_MS = 15_000L

    /** Scan interval when battery < 20% (sparse) */
    const val BLE_SCAN_INTERVAL_LOW_BATTERY_MS = 60_000L

    /** Scan duration per cycle */
    const val BLE_SCAN_DURATION_MS = 4_000L

    // --- Wi-Fi Direct ---

    /** Port for TCP socket data transfer over Wi-Fi Direct */
    const val WIFI_DIRECT_PORT = 8765

    /** Data size threshold (bytes) to upgrade from BLE to Wi-Fi Direct */
    const val WIFI_DIRECT_UPGRADE_THRESHOLD_BYTES = 4_096

    // --- Sync Protocol ---

    /** Bloom filter size in bits (for ~1000 messages, ~1% false positive rate) */
    const val BLOOM_FILTER_SIZE_BITS = 9_600

    /** Number of hash functions for the Bloom filter */
    const val BLOOM_FILTER_HASH_COUNT = 7

    /** Maximum time budget for a single peer sync session (seconds) */
    const val SYNC_TIME_BUDGET_SECONDS = 30

    /** Maximum data budget for a single peer sync session (bytes) */
    const val SYNC_DATA_BUDGET_BYTES = 256 * 1024 // 256 KB

    /** Minimum interval between re-syncs with the same peer */
    const val PEER_RESYNC_COOLDOWN_MS = 30_000L

    // --- Foreground Service ---

    /** Notification channel ID for the mesh relay service */
    const val NOTIFICATION_CHANNEL_ID = "meshaid_mesh_relay"

    /** Foreground service notification ID */
    const val FOREGROUND_NOTIFICATION_ID = 1001

    /** SOS active notification ID */
    const val SOS_NOTIFICATION_ID = 1002
}
