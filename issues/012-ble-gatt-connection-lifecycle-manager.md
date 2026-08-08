# Issue 012: BLE GATT Connection Lifecycle Manager

## Objective
Refine GATT client and server managers (`BleGattClientManager`, `BleGattServerManager`) to manage connections, negotiate MTU size (512 bytes), and notify listeners.

## Context
Standard BLE connections can be unstable. We need reliable state managers that negotiate maximum MTU bounds to allow transmitting packet buffers, and handle reconnection/disconnection hooks gracefully.

## Scope
- Refine `BleGattClientManager.kt` and `BleGattServerManager.kt` in `:transport:ble`.
- Implement MTU size negotiation logic up to 512 bytes.
- Expose connection state flows (`isConnected`, `isReconnecting`) through `TransportConnection`.

## Requirements
1. Implement retry loops (up to 3 times) for client GATT connection attempts.
2. Listen to GATT connection state changes and clean up resources (GATT client close, server notify) on disconnect.
3. Throw descriptive `TransportException` on failure.

## Dependencies
- #011: Nearby Device BLE Discovery

## Parallel Work
- Can be worked on in parallel with Wi-Fi Direct features.

## Acceptance Criteria
- GATT connection completes successfully between client and server devices.
- MTU is negotiated to 512 bytes on connect.
- Connections close cleanly on demand.

## Testing
- Log MTU negotiations.
- Simulate disconnects by turning off Bluetooth on one device and verify the other updates state to disconnected within 5 seconds.

## Definition of Done
- [ ] GATT connection establishment verified.
- [ ] MTU negotiation completed.
- [ ] Cleanup on disconnect implemented.

## Out of Scope
- Passing business message packets or sync bytes.

## Suggested commit message
`fix: enhance BLE GATT client/server connection lifecycle and MTU negotiation`
