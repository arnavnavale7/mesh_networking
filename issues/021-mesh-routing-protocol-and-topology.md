# Issue 021: Mesh Routing Protocol and Topology

## Objective
Design and implement the logical mesh routing topology cache and routing tables inside `MeshRouter`.

## Context
For messages to reach devices out of immediate radio range, nodes must maintain a local routing table mapping peer fingerprints to intermediate hop addresses.

## Scope
- Refine `MeshRouter.kt` under `:mesh:routing`.
- Implement routing table classes mapping `destinationFingerprint` -> `nextHopPeerAddress`.
- Add simple distance-vector updates (hop counts, link qualities).

## Requirements
1. Define a local routing cache containing: destination ID, next hop MAC, total hop count, and last updated timestamp.
2. Expire routing table entries that have not been refreshed for more than 5 minutes.
3. Expose the routing table status stream to the UI view models.

## Dependencies
- #007: Domain Model Definitions
- #013: Peer Identity Exchange Handshake

## Parallel Work
- Can be worked on in parallel with Store and Forward tasks.

## Acceptance Criteria
- Routing table compiles.
- Discovered devices are registered as direct 1-hop routes.

## Testing
- Unit tests verifying addition, expiration, and lookup of routes in the routing table.

## Definition of Done
- [ ] Routing cache data structure implemented.
- [ ] Route entry expiration logic completed.

## Out of Scope
- Actually forwarding chat packets (handled in #022).

## Suggested commit message
`feat: implement local routing table and distance-vector route cache for mesh routing`
