# 📡 Transport Layer & Ad-hoc Connectivity

This document details the transport layer architecture of MeshAid, covering BLE GATT discovery/connections and Wi-Fi Direct socket communication.

---

## 🗺 Overview

The `:transport` module abstracts all physical communication logic under a unified set of interfaces (`Transport`, `TransportConnection`, and `TransportPeer`). This allows the upper routing layer to remain protocol-agnostic.

---

## 🛜 Bluetooth Low Energy (BLE)

BLE is optimized for low-power, continuous background discovery and small metadata exchanges.

### 1. Peer Discovery
- **`BleAdvertiser`**: Frequently broadcasts advertising packets containing the custom MeshAid Service UUID.
- **`BleScanner`**: Actively scans for advertising packets containing the MeshAid Service UUID to dynamically build a local map of nearby peers.

### 2. GATT Connection Lifecycle
When two BLE peers decide to connect, they establish a GATT (Generic Attribute Profile) client-server relationship:
- **`BleGattServerManager`**: Starts a local GATT server, hosting characteristics for reading peer information, writing message envelopes, and initiating sync sessions.
- **`BleGattClientManager`**: Connects to a remote GATT server, negotiates MTU size (up to 512 bytes for optimal packet transfer), and performs read/write operations.

```
       ┌─────────────────┐                      ┌─────────────────┐
       │   BLE Client    │                      │   BLE Server    │
       │ (GattClientMgr) │                      │ (GattServerMgr) │
       └────────┬────────┘                      └────────┬────────┘
                │       GATT Connection Request          │
                ├───────────────────────────────────────>│
                │       MTU Size Negotiation (512B)      │
                │<======================================>│
                │      Write Characteristic (Payload)    │
                ├───────────────────────────────────────>│
                │       Notification (Acknowledge)       │
                │<───────────────────────────────────────┤
```

---

## ⚡ Wi-Fi Direct (P2P)

Wi-Fi Direct provides high-throughput, short-range IP-based connections, suitable for bulk history synchronization, large image file transfers, or map cache distribution.

### 1. Discovery and Group Formation
- **`WifiDirectTransport`**: Coordinates with the Android `WifiP2pManager` to scan for peers and initiate group invitations.
- One device is designated as the **Group Owner (GO)**, acting as the DHCP server, while other devices connect as clients.

### 2. Socket Communication
- **`WifiDirectConnection`**: Once the group connection is established and IP addresses are assigned, devices establish a raw TCP socket connection (`java.net.Socket`).
- Data is streamed using `DataInputStream` and `DataOutputStream` wrapped in coroutines to prevent UI blocking.
