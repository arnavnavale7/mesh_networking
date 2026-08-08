# Issue 054: Automatic Cloud Synchronization

## Objective
Configure background cloud sync tasks using Android `WorkManager` to push SOS alerts and critical hazard reports when online access is restored.

## Context
When connectivity is recovered, local reports collected during off-grid operations should be synced to central disaster management servers to aid relief agencies.

## Scope
- Create `CloudSyncWorker.kt` in `:app` or `:mesh`.
- Implement simple HTTP API clients (using Ktor or Retrofit) to POST records.
- Schedule sync tasks dynamically.

## Requirements
1. Trigger `WorkManager` tasks configured with `NetworkType.CONNECTED` constraints.
2. Query and push local `MessageEntity` rows of type `SOS` or `BULLETIN` that have not been synced yet.
3. Keep track of uploaded states by flagging a `isSyncedToCloud` column in the database.

## Dependencies
- #006: Room Database Schema Expansion
- #053: Network Connectivity Detector

## Parallel Work
- Can be worked on in parallel with UI theme refinements.

## Acceptance Criteria
- Device in offline mode gathers SOS reports.
- Connecting to Wi-Fi triggers `WorkManager` sync task in the background.
- Server receives reports, and local DB entries update their synced flags.

## Testing
- Verify background worker execution conditions and check network payload headers.

## Definition of Done
- [ ] WorkManager sync class defined.
- [ ] API upload calls configured.
- [ ] Synced flags updated in DB.

## Out of Scope
- Syncing peer-to-peer chat conversations (these remain local-only for privacy).

## Suggested commit message
`feat: implement background WorkManager cloud sync for critical SOS and hazard reports`
