# Issue 037: Bluetooth Incident Sharing and Relay

## Objective
Implement serialization and gossip propagation rules to share hazard reports over the BLE mesh.

## Context
A report created on one device must propagate to other devices in the disaster area so that everyone has a consistent view of local hazards.

## Scope
- Define protobuf parsing logic for incident payloads.
- Integrate hazard sharing inside `MeshRouter` routing and syncing flows.

## Requirements
1. Define a specific `IncidentPayload` protobuf structure.
2. Register incident reports as high-priority sync items in the `SyncEngine` list.
3. Automatically forward received incident reports to other connected neighbors.

## Dependencies
- #022: Bluetooth Message Relay Service
- #036: Create Incident Report Flow

## Parallel Work
- Can be worked on in parallel with help request mesh propagation.

## Acceptance Criteria
- Device A creates an incident report.
- Device B, on connecting to A via BLE, syncs and inserts the report into its own database.

## Testing
- Setup a two-device run and verify that creating a hazard on A results in B inserting it within 10 seconds of connection.

## Definition of Done
- [ ] Protobuf incident payload defined.
- [ ] SyncEngine integration completed.
- [ ] Duplicate protection validated.

## Out of Scope
- Displaying reports on the offline map.

## Suggested commit message
`feat: implement incident report serialization and BLE mesh propagation`
