# MeshAid: Peer-to-Peer Off-Grid Mesh Networking Application

MeshAid is a robust, decentralised mobile application built for Android that enables text communication, location sharing, and emergency broadcasting without cellular coverage or internet connectivity. It uses Bluetooth Low Energy (BLE) and Wi-Fi Direct to form local, ad-hoc mesh networks.

---

## 🏛 Architecture & Project Structure

The project follows clean architecture principles and is divided into four main Gradle modules to decouple UI logic, business domain rules, network synchronization, and hardware-specific transport protocols.

```mermaid
graph TD
    app[app module - Jetpack Compose UI & DI] --> mesh[mesh module - Sync Engine & Message Queue]
    app --> transport[transport module - BLE & Wi-Fi Direct]
    app --> core[core module - DB, Models & Crypto]
    mesh --> transport
    mesh --> core
    transport --> core
```

- **`:app`**: Contains the Jetpack Compose user interface, UI models, ViewModels, and Hilt Dependency Injection modules that bind everything together.
- **`:mesh`**: Contains the message routing and synchronization layer (`SyncEngine`, `MessageQueue`, and `MeshRouter`) that handles Bloom filters, sync packets, and priority message processing.
- **`:transport`**: Implements the concrete network communication protocols for Bluetooth Low Energy (BLE) and Wi-Fi Direct.
- **`:core`**: Contains database entities (Room), local database access objects (DAOs), common data models (e.g. `MessageEnvelope`, `Peer`), encryption utilities (`CryptoManager`), and global constants.

---

## 🛠 Tech Stack

- **Language**: 100% Kotlin
- **UI Framework**: Jetpack Compose
- **Concurrency**: Kotlin Coroutines & Asynchronous Flow
- **Dependency Injection**: Dagger Hilt
- **Local Database**: Room persistence library
- **Serialization**: Kotlinx Serialization with Protocol Buffers (Protobuf) for compact mesh packet payloads
- **Build System**: Gradle 8.7 (Kotlin DSL)

---

## 📖 Component Documentation

To dive deeper into the technical implementation of each system layer, refer to the following documentation files under `docs/`:

1. 📂 [Architectural Overview](file:///c:/Users/ushir/OneDrive/Desktop/mesh_nerworking/docs/architecture.md) - Details on Clean Architecture, Dependency Injection, and system boundary interactions.
2. 📂 [Sync Protocol & Routing Engine](file:///c:/Users/ushir/OneDrive/Desktop/mesh_nerworking/docs/sync_engine.md) - Details on how peer messages are prioritized, queueing mechanisms, and sync negotiation using Bloom Filters.
3. 📂 [Transport Protocols (BLE & Wi-Fi Direct)](file:///c:/Users/ushir/OneDrive/Desktop/mesh_nerworking/docs/transport_layer.md) - Explains how peers discover each other, form connections, and exchange raw bytes via BLE GATT/L2CAP and Wi-Fi Direct.
4. 📂 [Database Persistence Schema](file:///c:/Users/ushir/OneDrive/Desktop/mesh_nerworking/docs/database.md) - Documents the Room database entities, indexes, and local caching schemas for messages and peers.
5. 📂 [UI Screen & Navigation Flow](file:///c:/Users/ushir/OneDrive/Desktop/mesh_nerworking/docs/ui_ux_navigation.md) - Covers onboarding flows, Chat view states, Map integrations, and Emergency/SOS broadcasts.

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Koala / Ladybug or newer
- JDK 21 configured (a compatible JDK path can be defined in `gradle.properties` under `org.gradle.java.home`)
- Two or more Android devices supporting BLE and Wi-Fi Direct for runtime peer-to-peer testing

### Building and Running Tests

You can build the project and execute unit tests from the command line using the Gradle wrapper:

```powershell
# Run all unit tests across all modules
./gradlew.bat test

# Assemble the debug build APK
./gradlew.bat assembleDebug
```