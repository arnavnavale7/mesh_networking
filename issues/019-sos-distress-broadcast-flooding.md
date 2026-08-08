# Issue 019: SOS Distress Broadcast Flooding

## Objective
Implement unencrypted BLE advertising flooding and raw socket broadcasting for immediate, connection-less propagation of SOS signals.

## Context
When a user is in danger, they cannot wait to establish GATT connections or handshakes. The application must broadcast the SOS payload directly in the BLE advertising payload itself, allowing any device in range to decode and display the distress alert immediately.

## Scope
- Modify `BleAdvertiser` to broadcast the compact SOS payload in Manufacturer Data fields when SOS mode is active.
- Modify `BleScanner` to parse and extract SOS payloads from discovered advertisements without connecting.
- Trigger immediate DB storage and alert handlers on receipt.

## Requirements
1. Pack SOS categories, GPS, and fingerprint into the limited 26-byte BLE advertising manufacturer data segment.
2. Cycle BLE advertising mode to high-frequency settings (low latency) during active SOS state.
3. Broadcast SOS advertisements continuously (e.g. every 100ms) while distress mode is active.

## Dependencies
- #011: Nearby Device BLE Discovery
- #018: SOS Emergency Payload and Creation

## Parallel Work
- Can be worked on in parallel with map rendering issues.

## Acceptance Criteria
- Device A triggers SOS mode.
- Device B, scanning nearby, extracts the category, group size, and location from A's advertisement without establishing any GATT connection.

## Testing
- Setup two test devices. Verify that device B detects and parses Device A's SOS within 2 seconds of A activating distress mode.

## Definition of Done
- [ ] BleAdvertiser configured for SOS manufacturer data.
- [ ] BleScanner parses unencrypted advertisement payloads.
- [ ] High-frequency broadcast settings active during distress.

## Out of Scope
- Syncing complete message history logs.

## Suggested commit message
`feat: implement zero-connection BLE advertising flooding for immediate SOS broadcast`
