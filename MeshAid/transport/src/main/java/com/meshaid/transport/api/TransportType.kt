package com.meshaid.transport.api

/**
 * Enum defining the supported physical communication media.
 *
 * Designed to be highly extensible for future additions of long-range protocols like LoRa.
 */
enum class TransportType {
    BLE,
    WIFI_DIRECT,
    WIFI_AWARE,
    LORA
}
