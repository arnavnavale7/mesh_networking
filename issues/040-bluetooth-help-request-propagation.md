# Issue 040: Bluetooth Help Request Propagation

## Objective
Implement serialization and gossip propagation rules to share help requests over the BLE mesh.

## Context
Help requests must propagate across multiple hops to reach potential volunteers or central collection points.

## Scope
- Define `HelpRequestPayload` protobuf schemas.
- Hook up help request synchronization inside `SyncEngine` and `MeshRouter`.

## Requirements
1. Define a specific `HelpRequestPayload` protobuf structure.
2. Share help requests as prioritized payloads in Bloom Filter exchange sessions.
3. Automatically forward incoming requests to other connected devices.

## Dependencies
- #022: Bluetooth Message Relay Service
- #039: Help Request Data Model and Flow

## Parallel Work
- Can be worked on in parallel with incident sharing.

## Acceptance Criteria
- Device A creates a help request.
- Device B (middleman) connects to A, receives the request, and carries it.
- Device C connects to B, syncs, and inserts A's request into its local database.

## Testing
- Test multi-hop propagation by tracing database entries across three devices.

## Definition of Done
- [ ] Protobuf payload model configured.
- [ ] SyncEngine integrations verified.
- [ ] Gossip routing functional.

## Out of Scope
- Displaying help requests in a map layer (handled in UI issues).

## Suggested commit message
`feat: implement help request serialization and BLE mesh gossip propagation`
