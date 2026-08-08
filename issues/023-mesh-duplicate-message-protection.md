# Issue 023: Mesh Duplicate Message Protection

## Objective
Implement validation of Bloom Filters and optimize the `SeenMessageEntity` lookups to prevent network flooding loops.

## Context
In flooding/gossip routing, nodes receive the same packet from multiple paths. Without deduplication, the network will loop infinitely. The Bloom Filter must quickly verify message presence before receiving duplicates.

## Scope
- Refine `BloomFilter.kt` and `SeenMessageDao.kt` in `:mesh` and `:core`.
- Check seen lists before processing any packet received during GATT sync sessions.

## Requirements
1. Implement seen validation checks at the socket connection collection layer.
2. Purge SeenMessage history older than 48 hours to prevent database size inflation.
3. Optimize hashing functions in `BloomFilter` to keep false positive rate (FPR) below 1%.

## Dependencies
- #014: Protobuf Serialization for Messaging
- #022: Bluetooth Message Relay Service

## Parallel Work
- Can be worked on in parallel with LLM runtime testing.

## Acceptance Criteria
- Device receives the same message ID from multiple peers but only processes and relays it once.
- Subsequent duplicates are discarded before DB write.

## Testing
- Unit tests verifying that duplicate message envelopes are identified and dropped.
- Bloom Filter unit test verifying mathematical collision rate bounds.

## Definition of Done
- [ ] Seen list checks integrated in MeshRouter.
- [ ] Bloom filter hash optimization complete.
- [ ] Seen database cleanup task implemented.

## Out of Scope
- Sync conflict resolution (Last-Write-Wins rules, handled in Phase 13).

## Suggested commit message
`perf: optimize Bloom Filter hash metrics and integrate seen-message checks`
