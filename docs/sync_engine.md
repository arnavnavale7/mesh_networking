# 🔄 Synchronization Engine & Protocol

This document covers how peers in the MeshAid network reconcile message history, manage sync schedules, utilize Bloom Filters, and prioritize message propagation.

---

## 🚀 Overview

In a decentralized peer-to-peer network, devices connect and disconnect dynamically. The **`SyncEngine`** is responsible for ensuring that all nodes eventually reach consistency, propagation of new messages is fast, and bandwidth consumption remains minimal.

---

## 🧮 Bloom Filter Reconciliation

To avoid sending the entire local database of message IDs to verify which messages a peer is missing, MeshAid utilizes a space-efficient probabilistic data structure: a **Bloom Filter**.

### The Reconciliation Algorithm

```mermaid
sequenceDiagram
    participant PeerA as Peer A (Local)
    participant PeerB as Peer B (Remote)

    Note over PeerA, PeerB: Connection Established
    PeerA->>PeerA: Generate Bloom Filter containing seen message IDs
    PeerA->>PeerB: Send Bloom Filter packet
    PeerB->>PeerB: Query local database against Peer A's Bloom Filter
    Note over PeerB: Find messages that are NOT in the Bloom Filter
    PeerB->>PeerA: Send missing message envelopes (Protobuf packets)
    PeerA->>PeerA: Insert received messages into Database
```

1. **Bloom Filter Exchange**: When Peer A establishes a transport connection with Peer B, it generates a Bloom Filter of its local seen messages database and sends the filter to Peer B.
2. **Evaluation**: Peer B checks each message it holds in its local database against Peer A’s Bloom Filter.
3. **Payload Exchange**: If Peer B finds messages that do not match the Bloom Filter (probabilistic check indicating Peer A does not have them), Peer B serializes these messages and sends them to Peer A.
4. **Iterative Sync**: Both peers run this routine symmetrically to achieve full reconciliation.

---

## 📦 Protobuf Serialization

Because BLE transmission packets and Wi-Fi Direct payloads are subject to strict MTU constraints and connection reliability:
- Messages are converted to bytes using Kotlinx Serialization with the **Protocol Buffers (Protobuf)** format.
- This creates highly compact binary payloads compared to JSON, saving energy and maximizing transfer success rate over poor connections.

---

## 🚨 Message Prioritization

Messages are prioritized in the `MessageQueue` and processed based on their `MessagePriority` level:

| Priority | Type | Description | Propagation Mode |
| --- | --- | --- | --- |
| `SOS` | Critical | SOS beacons, health updates, emergency broadcasts | Immediate broadcast flood to all connected peers |
| `HIGH` | Alert | Location shares, direct user-to-user pings | Direct route forwarding with prioritized queue status |
| `NORMAL` | Chat | Standard peer-to-peer messaging | Scheduled sync queue processing |
