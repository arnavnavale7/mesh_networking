# Issue 006: Room Database Schema Expansion

## Objective
Expand the local Room database database schema (`MeshAidDatabase`) with tables and access objects (DAOs) for emergency resource structures, hazard incidents, help requests, and volunteer settings.

## Context
MeshAid relies on local persistence for all offline features. The database must support new tables representing local resources, user-reported incidents, distress/help requests, and volunteer configuration profiles before implementing the business logic layers.

## Scope
- Create Room database entity classes for:
  - `ResourceEntity` (shelters, hospitals, food/water distributions)
  - `IncidentEntity` (active fire, flood, blockage reports)
  - `HelpRequestEntity` (distress tickets created by users)
  - `VolunteerEntity` (availability states and local match profiles)
- Implement matching DAOs for insertion, queries, and updates.
- Register new entities in `MeshAidDatabase.kt` and handle schema migrations.

## Requirements
1. Define primary keys, indexes, and database relationships (e.g. coordinates indexes for fast location queries).
2. Implement Room transactions for batch loading resource locations.
3. Configure simple fallback migration rules to avoid database crashes during development.

## Dependencies
- #004: Module and Package Structure Alignment

## Parallel Work
- Can be worked on in parallel with #005 and #007.

## Acceptance Criteria
- Database compiles with new entities.
- Room database schema export runs successfully.

## Testing
- Implement database unit tests verifying CRUD operations for the new tables.

## Definition of Done
- [ ] Entities defined and registered.
- [ ] DAOs implemented.
- [ ] Migration strategies verified.

## Out of Scope
- Writing UI rendering views for map markers.

## Suggested commit message
`db: expand Room database schema with Resource, Incident, HelpRequest, and Volunteer tables`
