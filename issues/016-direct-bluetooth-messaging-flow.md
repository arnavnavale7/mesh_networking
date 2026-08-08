# Issue 016: Direct Bluetooth Messaging Flow

## Objective
Integrate the transmission of chat envelopes over active BLE transport connections.

## Context
Before implementing multi-hop mesh routing, the application must be able to send simple, direct single-hop messages to a peer that is within range.

## Scope
- Refine `BleTransport.kt` to transmit byte envelopes through write characteristics.
- Coordinate with `SyncEngine` to immediately push newly sent messages if the target peer is currently connected.

## Requirements
1. Implement a send buffer in `BleTransport` to queue write packets.
2. Check if a connection exists for a given peer address before trying to write.
3. Handle write failures by marking database records as `PENDING` and queuing for retry.

## Dependencies
- #012: BLE GATT Connection Lifecycle Manager
- #013: Peer Identity Exchange Handshake
- #014: Protobuf Serialization for Messaging
- #015: Local Message History Persistence

## Parallel Work
- Can be worked on in parallel with Chat UI development.

## Acceptance Criteria
- Tapping 'Send' on device A transmits the message to device B over BLE.
- Device B receives the packet, decodes it, and saves it to its database.

## Testing
- Setup a two-device test run and log successful packet transmission and signature validation.

## Definition of Done
- [ ] Message transport over BLE GATT characteristic functional.
- [ ] Error conditions handled.

## Out of Scope
- Relay routing (multi-hop mesh propagation).

## Suggested commit message
`feat: implement single-hop direct message transmission over BLE GATT`
