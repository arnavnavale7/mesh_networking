# Issue 007: Domain Model Definitions

## Objective
Define Kotlin domain models representing core business objects independent of Room database entity configurations.

## Context
Clean architecture requires decoupling database entities (`PeerEntity`, `MessageEntity`) from domain business logic. This issue establishes clean model representations for map resource points, incident alerts, help tickets, and volunteer profiles.

## Scope
- Create data models for Map Resources, Incidents, Help Requests, and Volunteers in `:core:model`.
- Implement mapper extension functions to convert between Room database entities and domain models.

## Requirements
1. Implement clean domain objects (e.g., `HelpRequest` with properties like category, geolocation, group size, urgency status).
2. Write unit tests for mapping functions.
3. Ensure serialization parameters (Kotlinx Serialization annotations) are configured.

## Dependencies
- #004: Module and Package Structure Alignment

## Parallel Work
- Can be worked on in parallel with #006.

## Acceptance Criteria
- Domain model classes created under `:core:model`.
- Mapper tests pass.

## Testing
- Execute unit tests verifying mappings between DB entities and Domain objects.

## Definition of Done
- [ ] Domain structures created.
- [ ] Mapping utilities tested.

## Out of Scope
- Code logic changes in `MeshRouter` or UI files.

## Suggested commit message
`core: implement domain data models and mappings for off-grid operations`
