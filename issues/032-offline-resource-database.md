# Issue 032: Offline Resource Database

## Objective
Implement local storage and loading routines for local disaster resources (shelters, hospitals, food/water distribution points).

## Context
When off-grid, users must be able to search for nearby points of interest (POI). The application should load a seed database containing regional shelters and medical assets from a static asset file during onboarding.

## Scope
- Refine `ResourceEntity` in `:core`.
- Implement a CSV/JSON parser in `:core` to read bundled resource lists.
- Seed database tables on first launch.

## Requirements
1. Define resource parameters: category (Shelter, Medical, Water, Food), name, capacity, coordinates, status (Open, Full, Closed), and description.
2. Implement transaction hooks to seed database within `restoreIdentity()` or first-launch callbacks.
3. Add search queries in `PeerDao` or a new `ResourceDao` to query resources by type and proximity.

## Dependencies
- #006: Room Database Schema Expansion
- #008: Username and Cryptographic Identity Flow

## Parallel Work
- Can be worked on in parallel with Bluetooth protocol definitions.

## Acceptance Criteria
- Seeding parses and populates `ResourceEntity` table.
- Database queries return regional points of interest without networking.

## Testing
- Unit test verifying parser correctly translates csv rows into Room entities.
- Verify table has rows after first app installation.

## Definition of Done
- [ ] CSV parser written.
- [ ] Database seeding active.
- [ ] Resource queries implemented.

## Out of Scope
- Dynamic user edits to resources (handled in Phase 13).

## Suggested commit message
`feat: implement offline emergency resource database and seed data loader`
