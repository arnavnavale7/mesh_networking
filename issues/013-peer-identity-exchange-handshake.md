# Issue 013: Peer Identity Exchange Handshake

## Objective
Design and implement a post-connection exchange protocol where peers trade display names, public keys, and signatures to register each other in local registries.

## Context
When two devices connect via BLE, they only know each other's MAC addresses. The application must perform an immediate cryptographic handshake to swap usernames and public keys before initiating chat or sync sessions.

## Scope
- Implement handshake state machine in `:transport:ble`.
- Read and verify remote identity packets during client/server connection initialization.
- Write verified peer records to the local `PeerEntity` database via `PeerDao`.

## Requirements
1. Define a specific `IdentityExchange` protobuf structure.
2. Exchange identity frames right after MTU is negotiated.
3. Validate ECDSA signatures over the identity packet to prevent spoofing.
4. Save peer public key and display name in `PeerEntity` database.

## Dependencies
- #007: Domain Model Definitions
- #012: BLE GATT Connection Lifecycle Manager

## Parallel Work
- Can be worked on in parallel with messaging UI tasks.

## Acceptance Criteria
- Connection automatically completes handshake.
- Discovered MAC address is resolved to user display name (e.g. "Device 3a1b7f" changes to "Alice").
- Peer is added to `PeerEntity` DB table.

## Testing
- Unit test verification of the signature check during handshake.
- Log identity exchange success on two connected devices.

## Definition of Done
- [ ] Protobuf identity structure defined.
- [ ] Handshake protocol implemented.
- [ ] Peer database entries updated dynamically.

## Out of Scope
- Syncing database history (handled in Phase 7).

## Suggested commit message
`feat: implement peer identity exchange handshake and signature validation`
