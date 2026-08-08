# Issue 030: GPS Location and Tracking

## Objective
Integrate the Android location service (FusedLocationProviderClient) to acquire GPS coordinates, display user position, and store track history.

## Context
Offline maps need GPS coordinates to show users where they are. In emergency settings, raw coordinates must be retrieved directly from the device's hardware sensors, even without cellular towers or Wi-Fi triangulation.

## Scope
- Integrate `FusedLocationProviderClient` under `:core` and `:app`.
- Update `MapViewModel` to stream location coordinates.
- Draw a custom marker representing the user's real-time position on the map.

## Requirements
1. Implement request intervals (e.g. every 10 seconds under active tracking, scaling to 60 seconds to save battery).
2. Handle scenarios where GPS is disabled by notifying users to enable GPS settings.
3. Keep location tracking running inside the background service (`MeshService`) to attach current coordinates to outbound SOS alerts.

## Dependencies
- #010: Bluetooth Capability and Permissions
- #029: Offline Map Data Packaging and Storage

## Parallel Work
- Can be worked on in parallel with Volunteer matching logic.

## Acceptance Criteria
- User geolocates on the map without internet.
- Active coordinates update in real-time as the user walks.

## Testing
- Verify mock location provider reports coordinates that match the map indicator position.

## Definition of Done
- [ ] FusedLocationProviderClient configured.
- [ ] Map location overlay active.
- [ ] Background location tracking implemented.

## Out of Scope
- Syncing location history with remote servers (handled in Phase 14).

## Suggested commit message
`feat: integrate FusedLocationProviderClient for offline GPS tracking and map overlays`
