# Issue 014: Protobuf Serialization for Messaging

## Objective
Define Protobuf data structures and configure Kotlinx Serialization parameters to encode and decode message envelopes.

## Context
Mesh packets must be as small as possible to fit in BLE MTU bounds (512 bytes). Protocol Buffers (Protobuf) serialize Kotlin objects to compact byte arrays.

## Scope
- Integrate `kotlinx.serialization.protobuf` in `:core`.
- Refine annotations in `MessageEnvelope.kt` and create serializer models for specific payloads (ChatText, AckPayload).

## Requirements
1. Configure `@Serializable` annotations on all core communication classes.
2. Implement compression utilities to pack/unpack text chat bodies efficiently.
3. Handle backward compatibility (ignore unknown fields) for future payload iterations.

## Dependencies
- #007: Domain Model Definitions

## Parallel Work
- Can be worked on in parallel with local database tasks.

## Acceptance Criteria
- Message envelopes convert to byte arrays and back without errors.
- Payload footprint size is less than 200 bytes for standard text inputs (140 characters).

## Testing
- Unit tests that serialize and deserialize all message types, verifying output byte lengths.

## Definition of Done
- [ ] Protobuf serializers registered.
- [ ] Compression routines tested.

## Out of Scope
- Actually transmitting bytes over Bluetooth.

## Suggested commit message
`feat: configure Protobuf serialization and compression for message envelopes`
