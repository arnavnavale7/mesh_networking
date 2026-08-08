# Issue 055: Data Integrity and Conflict Handling

## Objective
Establish conflict resolution rules to merge offline database updates with cloud states without data loss.

## Context
When multiple off-grid networks reconnect to the internet, they will upload conflicting updates for resources and incidents. The server and app must coordinate to ensure newer timestamps take precedence.

## Scope
- Implement a merge reconciliation strategy in `CloudSyncWorker`.
- Handle pagination and batch parsing of server response conflict maps.

## Requirements
1. Compare server version records with local entity timestamps during sync initialization.
2. If the server has a newer update for a resource, overwrite the local Room DB state.
3. If the local device has a newer update, push it to the server.

## Dependencies
- #052: Conflict Resolution and Reconciliation
- #054: Automatic Cloud Synchronization

## Parallel Work
- Can be worked on in parallel with local data security checks.

## Acceptance Criteria
- Running sync reconciled both server and local databases to consistent states.
- Handled network interruptions mid-sync gracefully without duplicate entries.

## Testing
- Simulating server sync conflict scenarios in unit tests.

## Definition of Done
- [ ] Merge reconciler logic implemented.
- [ ] Transaction integrity wrappers tested.

## Out of Scope
- Dynamic maps UI redraw (handled in UX phases).

## Suggested commit message
`feat: implement database merge reconciler for online cloud synchronization`
