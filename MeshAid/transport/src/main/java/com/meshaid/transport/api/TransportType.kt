package com.meshaid.transport.api

/**
 * Types of transport available for mesh communication.
 * Designed to be extensible — LoRa will be added in Phase 4.
 */
enum class TransportType {
    BLE,
    WIFI_DIRECT,
    WIFI_AWARE,
    LORA
}
