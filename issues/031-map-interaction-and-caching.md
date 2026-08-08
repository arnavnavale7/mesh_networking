# Issue 031: Map Interaction and Caching

## Objective
Plot nearby peer locations on the offline map, configure custom marker overlays, and implement viewport calculations.

## Context
Situational awareness requires seeing other nodes on the map. We must extract location parameters from `PeerEntity` updates and display indicators for active and inactive peers.

## Scope
- Refine `MapScreen.kt` and `MapViewModel.kt`.
- Observe `PeerEntity` flows and place markers representing nearby users.
- Configure color codes for nodes based on connection status (e.g. green for active, grey for last-seen).

## Requirements
1. Query active locations from `PeerEntity` database.
2. Bind popup markers that show username, signal strength (RSSI), and time-since-last-seen when clicked.
3. Draw a circle representing accuracy bounds (radius based on GPS precision) around each peer.

## Dependencies
- #015: Local Message History Persistence
- #030: GPS Location and Tracking

## Parallel Work
- Can be worked on in parallel with incident reports.

## Acceptance Criteria
- Map plots markers for discovered peers.
- Click events display details panel showing peer statuses.

## Testing
- Verify that inserting mock peer records in database generates corresponding markers on the map screen.

## Definition of Done
- [ ] Peer coordinate observer active.
- [ ] Custom map markers implemented.
- [ ] Detail card popups verified.

## Out of Scope
- Drawing shelter details (handled in Phase 9).

## Suggested commit message
`feat: plot nearby peer locations and statuses on the offline map screen`
