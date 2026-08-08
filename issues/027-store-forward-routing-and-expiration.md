# Issue 027: Store-and-Forward Routing and Expiration

## Objective
Implement epidemic (store-carry-forward) routing policies and strict time-based packet expiration sweeps.

## Context
When no direct path exists to a destination, intermediate nodes act as physical carriers. The message is stored on passing devices and forwarded to any new device they encounter, until the packet's wall-clock time limit is hit.

## Scope
- Refine routing logic in `MeshRouter.kt` to allow store-carry-forward behavior.
- Implement background worker (WorkManager) or coroutine routine to periodically prune expired messages from local queues.

## Requirements
1. Allow intermediate devices to store packets that are not addressed to them in `MessageEntity` database.
2. Periodically (e.g. every 10 minutes) query and delete messages from the database where `System.currentTimeMillis() >= expiresAt`.
3. Set default expiry times: SOS alerts (48 hours), general chats (24 hours).

## Dependencies
- #022: Bluetooth Message Relay Service
- #026: Deferred Message Delivery Retry

## Parallel Work
- Can be worked on in parallel with map rendering issues.

## Acceptance Criteria
- Device B carries a message from A to C.
- If Device B does not connect to C within 24 hours, the message is automatically deleted from B's queue.

## Testing
- Unit tests validating that expired messages are pruned and not relayed.

## Definition of Done
- [ ] Epidemic routing storage rules implemented.
- [ ] Database sweep logic complete.
- [ ] TTL pruning unit tested.

## Out of Scope
- Secure database encryption (handled in Phase 15).

## Suggested commit message
`feat: implement store-carry-forward routing rules and automatic database expiration sweeps`
