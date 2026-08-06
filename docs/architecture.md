# 🏛 Architectural Design & Data Flow

This document details the architectural design of MeshAid, focusing on the separation of concerns, dependency injection, and data flow across modules.

---

## 🏗 Modular Structure

MeshAid is built using clean architecture principles, splitting code into feature/concern-specific modules. This ensures testability, loose coupling, and clear boundary interfaces.

```
                  ┌──────────────────────┐
                  │      :app Module     │
                  │ (Jetpack Compose UI) │
                  └──────────┬───────────┘
                             │
              ┌──────────────┴──────────────┐
              ▼                             ▼
   ┌──────────────────────┐      ┌──────────────────────┐
   │     :mesh Module     │      │  :transport Module   │
   │ (Routing & Sync)     │      │ (BLE & Wi-Fi Direct) │
   └──────────┬───────────┘      └──────────┬───────────┘
              │                             │
              └──────────────┬──────────────┘
                             ▼
                  ┌──────────────────────┐
                  │     :core Module     │
                  │ (Room DB, Models)    │
                  └──────────────────────┘
```

### Module Responsibilities

1. **`:core`**:
   - Holds shared data structures, database entity models (Room schemas), common data transfer models (`MessageEnvelope`, `Peer`, `MessageType`), cryptographic managers (`CryptoManager`), and constants.
   - It contains zero dependencies on business routing (`:mesh`) or communication layers (`:transport`), making it the core domain model layer.

2. **`:transport`**:
   - Implements native discovery and connection handling for BLE and Wi-Fi Direct protocols.
   - Exposes public APIs (`Transport`, `TransportConnection`, and `TransportPeer`) allowing outer layers to discover and send bytes without coupling to hardware implementation details.

3. **`:mesh`**:
   - Contains message validation, queueing, routing policies, and transactional message synchronization.
   - Leverages Bloom Filters to exchange message digests with connected peers and reconcile differences efficiently.

4. **`:app`**:
   - Houses the user application state, ViewModels, and Jetpack Compose screens.
   - Functions as the entry point and dependency coordinator, utilizing Hilt to instantiate modules and inject them into their respective contexts.

---

## 🔌 Dependency Injection (Dagger Hilt)

Hilt manages the life cycle of singletons and dependencies across the modules. Modules define components at the Application level:
- **`DatabaseModule`**: Provides the Room database instance (`MeshAidDatabase`) and its associated DAOs (`MessageDao`, `PeerDao`, `SeenMessageDao`).
- **`TransportModule`**: Binds BLE and Wi-Fi Direct transport managers as implementations of the unified `Transport` interface.
- **`MeshModule`**: Binds routing components, message queues, and sync engines.

---

## 🔄 Core Data Flow: Sending a Message

The sequence below illustrates how a new text message flows from the user interface to physical transmission across the mesh network.

```mermaid
sequenceDiagram
    participant UI as ChatScreen (UI)
    participant VM as ChatViewModel
    participant DB as MessageDao (Core DB)
    participant MS as MeshService (Mesh)
    participant MQ as MessageQueue (Mesh)
    participant SE as SyncEngine (Mesh)
    participant TC as TransportConnection (Transport)

    UI->>VM: User clicks 'Send'
    VM->>DB: Save MessageEntity (Status = PENDING)
    VM->>MS: notifyNewMessage(envelope)
    MS->>MQ: enqueue(envelope)
    MQ-->>MS: Queue update flow triggered
    MS->>SE: triggerSyncWithPeers()
    SE->>TC: sendBytes(serializedEnvelope)
    TC-->>SE: Transmission Complete
    VM->>DB: Update MessageEntity (Status = SENT)
```
