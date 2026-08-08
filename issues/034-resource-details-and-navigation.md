# Issue 034: Resource Details and Navigation

## Objective
Implement detail bottom sheets and off-grid bearing/distance calculations to assist users in navigating to resource locations.

## Context
When off-grid, normal turn-by-turn routing APIs are unavailable. The application must compute straight-line distance (Haversine formula) and compass bearing between the user and target pins, acting as an off-grid direction indicator.

## Scope
- Refine `MapScreen.kt` detail overlays.
- Implement distance/bearing calculators in `:core:util`.
- Create a compass navigation UI widget in the bottom sheet.

## Requirements
1. Show resource bottom sheet with name, capacity status, and open status.
2. Implement distance math using Haversine formula on geolocations.
3. Calculate target bearing angle relative to user's magnetic orientation.

## Dependencies
- #030: GPS Location and Tracking
- #033: Resource Visualization on Map

## Parallel Work
- Can be worked on in parallel with incident reporting.

## Acceptance Criteria
- Tapping a resource pin opens a bottom sheet.
- Sheet displays straight-line distance (e.g. "1.2 km away") and a compass needle pointing towards the resource.

## Testing
- Verify bearing calculations in unit tests by matching known coordinates.
- Verify details sheet opens and collapses correctly.

## Definition of Done
- [ ] Bottom details sheet implemented.
- [ ] Haversine formula unit tested.
- [ ] Bearing calculations verified.

## Out of Scope
- Turn-by-turn routing along roads (too heavy for MVP).

## Suggested commit message
`feat: implement resource detail bottom sheets and off-grid bearing indicators`
