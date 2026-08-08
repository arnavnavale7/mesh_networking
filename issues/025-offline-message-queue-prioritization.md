# Issue 025: Offline Message Queue Prioritization

## Objective
Implement a local outbound message queue (`MessageQueue`) that prioritizes packets by type and age, and handles database size evictions.

## Context
When offline, messages must wait in a local cache. The queue must prioritize SOS signals first, then medical warnings, and general chats last, while evicting lowest-priority items if storage limits are hit.

## Scope
- Refine `MessageQueue.kt` under `:mesh:queue`.
- Implement sorting algorithms (sort by priority, then creation time).
- Add size checks and eviction routines for general chat logs.

## Requirements
1. Sort queued items: SOS (0) > Medical (1) > Check-in (2) > General Chat (3).
2. Set a maximum queue threshold (e.g. 50MB or 5000 messages).
3. If threshold is exceeded, evict `GENERAL` priority messages starting with the oldest. Never evict `SOS` or `MEDICAL` entries unless expired.

## Dependencies
- #015: Local Message History Persistence

## Parallel Work
- Can be worked on in parallel with map tile loading tasks.

## Acceptance Criteria
- Messages are retrieved from queue in strict priority order.
- Adding a high-priority SOS item places it at the front of transmission queues.

## Testing
- Unit tests validating sorting order and eviction bounds when database reaches limit.

## Definition of Done
- [ ] Priority queue comparator implemented.
- [ ] Eviction rules active.
- [ ] Database size boundary tests pass.

## Out of Scope
- Actually executing Bluetooth write packets.

## Suggested commit message
`feat: implement priority queue sorting and storage-limit eviction in MessageQueue`
