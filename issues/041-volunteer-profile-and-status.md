# Issue 041: Volunteer Profile and Status

## Objective
Implement UI settings and local persistence for configuring volunteer capabilities and availability state.

## Context
MeshAid connects citizens in distress with nearby helpers. Users who want to help must configure a volunteer profile detailing their skills (First Aid, Rescue, Logistics) and toggle their active availability state.

## Scope
- Refine `VolunteerEntity` in `:core`.
- Create a Volunteer configuration section inside Settings.
- Persistent state mapping for active volunteer status.

## Requirements
1. Allow selecting skills: Medical/First Aid, Search & Rescue, Heavy Lifting, Transport/Vehicle, Supplies/Food.
2. Toggle switch to turn on/off "Active Volunteer Mode".
3. Save configuration locally (persists across app restarts).

## Dependencies
- #009: User Profile and Privacy Settings

## Parallel Work
- Can be worked on in parallel with map visualizations.

## Acceptance Criteria
- Volunteer tab lists selectable skill checkmarks.
- Toggling "Active Volunteer" modifies local DB records immediately.

## Testing
- Verify settings persist after killing and restarting the app.

## Definition of Done
- [ ] Volunteer configuration UI complete.
- [ ] Database updates tested.

## Out of Scope
- Actually executing matches with nearby requests (handled in #043).

## Suggested commit message
`feat: implement volunteer profile configuration UI and availability settings`
