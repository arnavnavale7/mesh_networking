# Issue 043: Volunteer Matching and Lifecycle

## Objective
Implement volunteer-request matching logic and the state transitions (Accept, Responded, Resolved) for help requests.

## Context
When a volunteer accepts a help request, the requester needs to be notified. This issue handles the offline action triggers and propagates the status updates back through the mesh.

## Scope
- Implement request status updates in `HelpRequestDao`.
- Create response packet flows in `MeshRouter`.
- Implement basic offline matching (e.g. highlight requests that match the volunteer's selected skills).

## Requirements
1. Define a `HELP_RESPONSE` packet containing: original request ID, volunteer username, volunteer contact description, status (ACCEPTED, RESOLVED), and signature.
2. Highlight matching requests in the UI feed (e.g. if request is "Medical" and volunteer has "First Aid" skill).
3. Update the local request status to `ACCEPTED` and sync this update back to the mesh.

## Dependencies
- #041: Volunteer Profile and Status
- #042: Nearby Help Requests UI List

## Parallel Work
- Can be worked on in parallel with LLM integration.

## Acceptance Criteria
- Clicking "Accept Help Request" on Device A sends a response.
- Device B (requester) receives this response over BLE, updates the request status, and displays "Help is on the way from [Volunteer]".

## Testing
- Verify state transitions in database unit tests.
- Simulate the end-to-end acceptance loop on two devices.

## Definition of Done
- [ ] Response packet structure implemented.
- [ ] Matching highlight UI completed.
- [ ] State transitions validated across mesh.

## Out of Scope
- Map routing directions (compass only).

## Suggested commit message
`feat: implement volunteer-request matching logic and offline acceptance loops`
