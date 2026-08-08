# Issue 035: Hazard Incident Report Schema

## Objective
Define the local database schema and data models for incident reports (floods, fires, blockades, structural damage).

## Context
Situational awareness requires tracking hazards. Incident reports must be modeled as database entries containing category types, timestamps, severity indicators, and geolocations, enabling clean local queries.

## Scope
- Refine `IncidentEntity` in `:core:database:entity`.
- Implement `IncidentDao` with queries to insert reports, load active hazards, and delete expired incidents.

## Requirements
1. Support category types: Flood, Fire, Road Blockage, Structural Damage, Dangerous Area.
2. Store coordinates, severity (Low, Medium, High, Critical), reporting user fingerprint, and timestamp.
3. Automatically delete records older than 24 hours.

## Dependencies
- #006: Room Database Schema Expansion

## Parallel Work
- Can be worked on in parallel with help request schemas.

## Acceptance Criteria
- Incident schema compiles.
- DAOs allow inserting and retrieving incident logs.

## Testing
- Unit tests verifying database operations and category serialization.

## Definition of Done
- [ ] Room database table configured.
- [ ] IncidentDao queries implemented.
- [ ] Pruning queries tested.

## Out of Scope
- Map overlays (handled in #038).

## Suggested commit message
`db: implement IncidentEntity schema and IncidentDao database queries`
