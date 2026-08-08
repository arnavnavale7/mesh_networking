# Issue 065: Unit Testing Routing and Sync

## Objective
Implement complete unit test coverage for Bloom Filters, routing algorithms, queue prioritization, and seen lists under the `:mesh` module.

## Context
Mesh operations must be verified before deployment. Having robust unit tests for Bloom Filter calculations, priority sorting, and routing rules prevents network loops during real-world tests.

## Scope
- Implement test suites under `:mesh:src:test:java`.
- Test classes: `BloomFilterTest.kt`, `SyncEngineTest.kt`, `MessageQueueTest.kt`, `MeshRouterTest.kt`.

## Requirements
1. Test Bloom Filter additions, contains, false positive rates, and serialization.
2. Test queue prioritization: verify SOS and medical messages sort first.
3. Test seen-message logic: check that duplicate message IDs are dropped immediately.

## Dependencies
- #023: Mesh Duplicate Message Protection
- #025: Offline Message Queue Prioritization
- #051: Seen Message Sync Protocol

## Parallel Work
- Can be worked on in parallel with UI theme refinements.

## Acceptance Criteria
- Unit tests run and pass successfully.
- Code coverage for core mesh package is above 80%.

## Testing
- Run `./gradlew.bat :mesh:test` to execute the unit tests.

## Definition of Done
- [ ] Bloom Filter tests completed.
- [ ] Queue sort tests verified.
- [ ] Deduplication tests pass.

## Out of Scope
- Bluetooth hardware tests (handled in #066).

## Suggested commit message
`test: add unit test suites for Bloom Filter math, message queue sorting, and deduplication`
