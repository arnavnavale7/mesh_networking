# Issue 011: Nearby Device BLE Discovery

## Objective
Optimize the `BleAdvertiser` and `BleScanner` implementations to scan, advertise, track signal strength (RSSI), and update the discovered peer list.

## Context
Continuous BLE scanning consumes high power. We must refine the current discovery logic to implement custom advertising payloads and battery-aware scan duty cycles.

## Scope
- Refine `BleAdvertiser.kt` and `BleScanner.kt` under `:transport:ble`.
- Incorporate BLE Service UUID and custom manufacturer data in advertising packets.
- Update `discoveredPeers` state stream in `BleTransport` with RSSI and connection strength.

## Requirements
1. Include custom service data containing display name and battery state in BLE advertisement packets.
2. Implement RSSI filters to avoid showing flaky, distant devices (cutoff threshold e.g. -95dBm).
3. Connect duty-cycle changes to the scan interval parameters (update intervals dynamically).

## Dependencies
- #010: Bluetooth Capability and Permissions

## Parallel Work
- Can be worked on in parallel with UI/UX modifications.

## Acceptance Criteria
- Running BLE discovery identifies nearby devices hosting MeshAid Service UUID.
- Discovered devices appear in the `PeersScreen` with real-time RSSI signal strengths.

## Testing
- Log output from two active test devices to verify they discover each other's custom advertisements within 10 seconds.

## Definition of Done
- [ ] BleAdvertiser payload structured.
- [ ] BleScanner RSSI filtering implemented.
- [ ] Discovery list updates reactively.

## Out of Scope
- Establishing connections or sending actual message packets (handled in subsequent issues).

## Suggested commit message
`feat: optimize BLE advertising payload, scanner filters, and RSSI tracking`
