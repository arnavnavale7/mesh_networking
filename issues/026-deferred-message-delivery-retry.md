# Issue 026: Deferred Message Delivery Retry

## Objective
Implement retry schedulers and target connection check loops to deliver deferred messages when destination peers become reachable.

## Context
In disaster zones, peers connect intermittently. The app must store messages in `PENDING` states and automatically trigger transmissions when a peer connection is established.

## Scope
- Implement a connection listener in `MeshRouter` that detects peer connection events.
- Implement retry intervals (exponential backoff) for failing transmissions.
- Integrate peer cooldown checks (`hasRecentlysynced`) in `BleTransport` to avoid redundant retries.

## Requirements
1. Trigger queue flush for a specific peer when they connect.
2. Mark messages as `PENDING` during connection timeouts.
3. Track and limit retry counts (e.g. max 5 retries per connection encounter).

## Dependencies
- #012: BLE GATT Connection Lifecycle Manager
- #025: Offline Message Queue Prioritization

## Parallel Work
- Can be worked on in parallel with Offline AI setups.

## Acceptance Criteria
- Device A writes message to offline B. Message remains `PENDING`.
- 10 minutes later, B comes into BLE range and connects.
- Queue automatically flushes and delivers message. Status transitions to `SENT`.

## Testing
- Simulate connection events in unit tests and verify the outbox queue triggers and transitions message states.

## Definition of Done
- [ ] Connection-triggered queue flush active.
- [ ] Exponential backoff retry logic tested.

## Out of Scope
- Syncing database hashes using Bloom Filters (handled in Phase 13).

## Suggested commit message
`feat: implement deferred message retry loops and connection-event queue flushes`
