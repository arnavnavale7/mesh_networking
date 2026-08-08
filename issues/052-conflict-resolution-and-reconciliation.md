# Issue 052: Conflict Resolution and Reconciliation

## Objective
Implement conflict resolution rules (Last-Write-Wins based on timestamps) and data reconciliation protocols.

## Context
Multiple nodes might update a resource status (e.g. marking a shelter "Full" vs "Open") while disconnected. The system must reconcile these conflicting reports when nodes sync.

## Scope
- Refine DAOs in `:core` to implement update-conflict checking.
- Implement version comparisons inside `SyncEngine`.

## Requirements
1. Use Last-Write-Wins (LWW) conflict strategy: when receiving updates for a resource, compare `lastUpdated` timestamps. Reject older updates.
2. If timestamps are identical, resolve conflicts cryptographically (e.g. sort alphabetically by reporting fingerprint).
3. Update local databases only with the resolved winning records.

## Dependencies
- #051: Seen Message Sync Protocol

## Parallel Work
- Can be worked on in parallel with security enhancements.

## Acceptance Criteria
- Database rejects updates that have older timestamps than the existing local record.
- Syncing two devices with conflicting reports results in both holding the newer update.

## Testing
- Unit tests verifying that older record updates do not overwrite newer entries in the database.

## Definition of Done
- [ ] Timestamp comparison logic implemented.
- [ ] Resolution rules integrated into DAO transactions.
- [ ] Database reconciliation tests pass.

## Out of Scope
- Syncing with online cloud servers (handled in Phase 14).

## Suggested commit message
`feat: implement Last-Write-Wins (LWW) conflict resolution for offline database updates`
