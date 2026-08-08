# Issue 050: Bluetooth Data Packet Protocol

## Objective
Define the unified Protobuf message payload schema that encompasses all types of data exchanged over Bluetooth transports.

## Context
MeshAid exchanges different types of data (text chat, SOS signals, hazard alerts, volunteer coordinates). Designing a single, extensible data packet protocol prevents serialization mismatches as features are added.

## Scope
- Create a comprehensive Protobuf schema file (`protocol.proto`) or a matching Kotlin serialization structure in `:core:model`.
- Support subtypes: `HELLO`, `USER_PROFILE`, `CHAT_MESSAGE`, `SOS_ALERT`, `HAZARD_REPORT`, `HELP_REQUEST`, `HELP_RESPONSE`, `DELIVERY_ACK`, `SYNC_REQUEST`, `SYNC_RESPONSE`.

## Requirements
1. The packet must contain headers: protocol version, sender public key, destination identifier, packet ID, timestamp, and signature.
2. Encapsulate specific payload objects inside a generic byte array field, or model as a union type.
3. Validate protocol version and discard packets with incompatible versions.

## Dependencies
- #014: Protobuf Serialization for Messaging

## Parallel Work
- Blocking issue for advanced routing features.

## Acceptance Criteria
- Protocol compiler generates serialization classes.
- Unit tests verify serialization of all subtypes to/from bytes.

## Testing
- Execute tests verifying that adding a new payload type does not break compatibility with older packet versions.

## Definition of Done
- [ ] Protobuf packet structures finalized.
- [ ] Multi-payload union model integrated.
- [ ] Version checks implemented.

## Out of Scope
- Actually implementing the sync engine loop logic.

## Suggested commit message
`feat: define unified Bluetooth data packet protocol and protobuf schemas`
