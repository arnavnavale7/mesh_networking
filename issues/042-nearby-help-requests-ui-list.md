# Issue 042: Nearby Help Requests UI List

## Objective
Implement a screen displaying nearby active help requests, sorted by straight-line distance and urgency.

## Context
Volunteers need a clear feed of active distress requests in their immediate area to coordinate rescue and supply operations without internet.

## Scope
- Create `HelpRequestsFeedScreen.kt` and view model in `:app`.
- Observe `HelpRequestEntity` database updates and map distance metrics.
- Sort feed: Critical/Rescue items first, sorted by closest distance.

## Requirements
1. Render cards for each active help request showing category, description, age of request, and number of people.
2. Query coordinates and compute distance using the Haversine utility.
3. Filter out expired help requests (expired by timestamp).

## Dependencies
- #034: Resource Details and Navigation
- #040: Bluetooth Help Request Propagation

## Parallel Work
- Can be worked on in parallel with chatbot UI files.

## Acceptance Criteria
- Screen lists active requests within range.
- Feed updates dynamically as new help requests are received via BLE sync.

## Testing
- Inject mock help requests at various coordinates and check if they sort correctly based on user GPS coordinates.

## Definition of Done
- [ ] Help requests feed UI completed.
- [ ] Haversine distance sorting integrated.
- [ ] Expiry filters active.

## Out of Scope
- Interactive map pins for help requests (handled in UX phases).

## Suggested commit message
`feat: implement nearby help requests feed UI sorted by distance and urgency`
