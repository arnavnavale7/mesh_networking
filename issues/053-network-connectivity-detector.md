# Issue 053: Network Connectivity Detector

## Objective
Implement network status tracking using Android `ConnectivityManager` to detect when internet becomes available.

## Context
MeshAid operates offline-first but must sync with cloud services when internet becomes available. The app must detect connectivity transitions dynamically.

## Scope
- Create `ConnectivityListener.kt` under `:core`.
- Expose a `StateFlow<Boolean>` representing active internet access.
- Display a status indicator (Online/Offline banner) on the main dashboard.

## Requirements
1. Use `ConnectivityManager.NetworkCallback` to listen to transport changes (Wi-Fi, Cellular).
2. Perform actual internet checks (e.g. pinging a reliable DNS address like 8.8.8.8) to confirm true gateway access.
3. Automatically notify dependent services when network states change.

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #010: Bluetooth Capability and Permissions

## Parallel Work
- Can be worked on in parallel with security audits.

## Acceptance Criteria
- Banners display "Offline Mode" when disconnected.
- Banners transition to "Online Mode" within 5 seconds of connection restoration.

## Testing
- Turn Wi-Fi/Cellular off and on on a device. Verify the flow emits corresponding boolean states.

## Definition of Done
- [ ] Connectivity callback registered.
- [ ] Active ping checks implemented.
- [ ] UI online indicator banner active.

## Out of Scope
- Actually executing HTTP requests (handled in #054).

## Suggested commit message
`feat: implement network connectivity listener and dashboard online-state indicator`
