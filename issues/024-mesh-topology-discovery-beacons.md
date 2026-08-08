# Issue 024: Mesh Topology Discovery Beacons

## Objective
Implement dynamic peer-to-peer route discovery using hello beacons and path cost updates.

## Context
Nodes move, enter, and leave range continuously. Devices must announce their presence and coordinate network paths by periodically broadcasting hello beacons.

## Scope
- Implement a periodic route announcement beacon in `MeshRouter`.
- Swap basic distance vectors (routes held) between connected devices.

## Requirements
1. Broadcast `HELLO` control packets containing own fingerprint, display name, and active routing table summary.
2. Update local route costs (hops count) when routing tables are swapped.
3. Detect connection losses and remove associated next-hop routes from tables.

## Dependencies
- #021: Mesh Routing Protocol and Topology
- #023: Mesh Duplicate Message Protection

## Parallel Work
- Can be worked on in parallel with map rendering development.

## Acceptance Criteria
- Device A and Device B swap route entries on connection.
- Device A registers that Device C is reachable via Device B (2 hops).

## Testing
- Unit tests simulating route vector propagation and verifying shortest path selection.

## Definition of Done
- [ ] Hello beacon loop implemented.
- [ ] Cost updates on swap active.
- [ ] Route purging on disconnect verified.

## Out of Scope
- Syncing text chats (handled in Phase 7).

## Suggested commit message
`feat: implement dynamic peer routing beacons and shortest-path distance vector updates`
