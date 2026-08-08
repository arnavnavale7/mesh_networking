# Issue 051: Seen Message Sync Protocol

## Objective
Refine and optimize the Bloom Filter-based seen message sync protocol inside `SyncEngine`.

## Context
When two devices connect, they must quickly identify what messages they need to trade. Exchanging a Bloom Filter represents a space-efficient way to find missing database records without sending full histories.

## Scope
- Refine `BloomFilter.kt` and `SyncEngine.kt` under `:mesh`.
- Implement dynamic sizing of Bloom filters based on total messages held.

## Requirements
1. Determine the expected item size dynamically and adjust filter byte-length to maintain < 1% false positive rate.
2. Exchange filters on connection initialization.
3. Compare local IDs against remote Bloom filters to build the push list.

## Dependencies
- #023: Mesh Duplicate Message Protection
- #050: Bluetooth Data Packet Protocol

## Parallel Work
- Can be worked on in parallel with online transitions.

## Acceptance Criteria
- Establishing a connection triggers manifest exchanges.
- Devices identify and push only missing messages.

## Testing
- Unit tests validating that the calculated Bloom Filter correctly identifies missing IDs in a mock database.

## Definition of Done
- [ ] Bloom Filter scaling math implemented.
- [ ] SyncEngine exchange steps integrated.
- [ ] Diff computation tests pass.

## Out of Scope
- Reconciling concurrent edits on the same resource (handled in #052).

## Suggested commit message
`feat: optimize Bloom Filter seen-message exchange and manifest comparison engine`
