# Issue 063: Database Corruption and Pruning

## Objective
Implement database integrity validation checks, automated recovery paths on file corruption, and database size pruning tasks.

## Context
Mobile database files can corrupt due to power loss or hardware faults. In disaster situations, database errors must be repaired immediately to restore access to critical local information.

## Scope
- Implement Room database integrity validation scripts.
- Configure auto-recovery handlers (wipes corrupted DB and seeds base resources again).
- Implement database pruning policies.

## Requirements
1. Run `PRAGMA integrity_check` on database open.
2. If file corruption is detected, delete database files, rebuild structures, and re-parse seed resources from assets.
3. Automatically delete old chat logs and seen logs periodically to keep DB size under 100MB.

## Dependencies
- #006: Room Database Schema Expansion
- #032: Offline Resource Database

## Parallel Work
- Can be worked on in parallel with database optimization.

## Acceptance Criteria
- Simulating a corrupted DB file results in automatic database rebuild.
- Clean database is generated and seeded successfully.

## Testing
- Inject corrupted database files and verify auto-recovery handles startup without crashing the app.

## Definition of Done
- [ ] Database integrity check integrated.
- [ ] Auto-rebuild logic implemented.
- [ ] Size pruner sweeps active.

## Out of Scope
- Wiping system keystore values.

## Suggested commit message
`fix: implement Room database integrity checks and automatic corruption recovery`
