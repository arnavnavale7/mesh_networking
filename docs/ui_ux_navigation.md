# 📱 UI, UX & Navigation Flow

This document details the user interface layout, screen flows, state management, and navigation structure of MeshAid.

---

## 🗺 Screen Map

The application consists of five primary UI screens built on Jetpack Compose, organized via a standard bottom navigation bar:

```mermaid
graph TD
    Splash[Splash/Launch] --> Onboarding[Onboarding Screen]
    Onboarding --> Dashboard[Main Dashboard / Bottom Nav]
    Dashboard --> ChatList[Chat List Screen]
    Dashboard --> MapScreen[Map Screen]
    Dashboard --> PeersScreen[Peers Screen]
    Dashboard --> SosScreen[SOS/Emergency Screen]
```

### 1. Onboarding Screen
- **Purpose**: Welcomes the user and requests necessary system permissions (Bluetooth, Location, Wi-Fi Direct).
- **Setup**: Allows the user to choose their unique Display Name.
- **View Model**: `OnboardingViewModel` (validates display name and permission states).

### 2. Chat List / Chat Screen
- **Purpose**: Displays a list of recent conversation threads with discovered peers, and an interactive chat view for exchanging messages.
- **Features**: Real-time status indicators (Connected/Disconnected/Pending Sync).
- **View Model**: `ChatViewModel` (manages reactive message stream from the database and coordinates with the `MeshService` to route user entries).

### 3. Map Screen
- **Purpose**: Visualizes coordinates of discovered peers to assist in search-and-rescue or local coordination.
- **Features**: Offline-compatible map tiles showing peer location markers and accuracy indicators.
- **View Model**: `MapViewModel` (streams coordinate flows from the database).

### 4. Peers Screen
- **Purpose**: Shows a detailed list of all nearby devices currently active in the mesh network.
- **Features**: Signals signal strengths, connection type indicators (BLE vs. Wi-Fi Direct), and connection toggle controls.
- **View Model**: `PeersViewModel` (watches active connections).

### 5. SOS Screen
- **Purpose**: Prompts emergency broadcasts to all nearby nodes in range immediately.
- **Features**: Giant SOS toggle switch, custom crisis category selectors (Medical, Fire, Flood, Entrapped), and continuous location transmission.
- **View Model**: `SosViewModel`.

---

## 🔄 State Management

All screens follow the **Unidirectional Data Flow (UDF)** pattern:
- **Events**: Sent by UI components (Composables) to the ViewModel in response to user actions (e.g., clicking a button, typing text).
- **UI State**: Formulated by ViewModels as Kotlin `StateFlow` types, which the UI observes and renders reactively.
- **Background Tasks**: Handled by launching coroutines in the `viewModelScope`.
