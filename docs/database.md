# 💾 Database Persistence & Caching Schema

This document covers the local persistence layout of MeshAid, detailing Room entities, relations, DAOs, and state management.

---

## 🏛 Database Class

**`MeshAidDatabase`** is the main persistence coordinator built on Android Room. It manages three primary tables:
1. `MessageEntity` - Stores message envelopes.
2. `PeerEntity` - Caches information about discovered/connected peers and their last known locations.
3. `SeenMessageEntity` - Stores IDs of all messages processed to optimize Bloom Filter checks.

---

## 📊 Database Entities

```mermaid
erDiagram
    PEER_ENTITY {
        String id PK
        String name
        Long lastSeen
        Boolean isConnected
        Double latitude
        Double longitude
        Long lastLocationUpdate
    }
    MESSAGE_ENTITY {
        String id PK
        String senderId
        String senderName
        String text
        Long timestamp
        Boolean isSos
        String priority
        String status
    }
    SEEN_MESSAGE_ENTITY {
        String messageId PK
        Long seenAt
    }
```

### 1. `PeerEntity`
Tracks metadata and physical location parameters of nearby users. Used for mapping coordinates and displaying peers.
- `id` (String, Primary Key): Unique device/user cryptographic identifier.
- `name` (String): Display name chosen by the user.
- `lastSeen` (Long): Timestamp of the last connection or beacon discovery.
- `isConnected` (Boolean): Flag indicating active connection status.
- `latitude` / `longitude` (Double): Last shared physical location.
- `lastLocationUpdate` (Long): Timestamp when location coordinates were last updated.

### 2. `MessageEntity`
Stores individual chat and SOS messages.
- `id` (String, Primary Key): Cryptographically secure random UUID.
- `senderId` (String): ID of the sending peer.
- `senderName` (String): Display name of the sender at the time of transmission.
- `text` (String): Text message payload.
- `timestamp` (Long): Send timestamp.
- `isSos` (Boolean): Flag designating emergency broadcast priority.
- `priority` (String): Maps to `MessagePriority` values (`LOW`, `NORMAL`, `HIGH`, `SOS`).
- `status` (String): Enum representing message state (`PENDING`, `SENT`, `FAILED`).

### 3. `SeenMessageEntity`
A ledger used by the `SyncEngine` to fast-query message presence.
- `messageId` (String, Primary Key): ID of the processed message.
- `seenAt` (Long): Insertion timestamp.

---

## 🔍 Data Access Objects (DAOs)

- **`PeerDao`**: Exposes functions for upserting peer structures, updating peer locations, and querying active/nearby peer counts.
- **`MessageDao`**: Offers transactions to insert messages, load active chat flows as reactive Kotlin Coroutines `Flow<List<MessageEntity>>`, and query unsent (PENDING) messages for retransmission.
- **`SeenMessageDao`**: Queries the list of seen message IDs to feed the Bloom Filter generation block.
