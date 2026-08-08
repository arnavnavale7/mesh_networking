# Issue 038: Hazard Map Layer Visualization

## Objective
Implement a map overlay layer that visualizes incident reports with custom markers color-coded by severity.

## Context
Visualizing hazards on a map helps users plan safe evacuation routes. Seeing nearby fires or road blockages prevents people from entering dangerous zones.

## Scope
- Refine `MapScreen.kt` and `MapViewModel.kt` under `:app`.
- Create a dedicated map overlay layer for incidents.
- Bind color schemes: fire (orange/red), flood (blue), blockage (dark grey).

## Requirements
1. Render icons based on incident categories.
2. Color-code icons: Red/Orange for Critical/High severity, Yellow for Medium, Grey for Low.
3. Automatically refresh the map layer when new incident reports are inserted into the database.

## Dependencies
- #031: Map Interaction and Caching
- #037: Bluetooth Incident Sharing and Relay

## Parallel Work
- Can be worked on in parallel with volunteer settings.

## Acceptance Criteria
- Map displays incident markers in their correct coordinates.
- Tapping a hazard marker displays a popup showing description and reporting time.

## Testing
- Insert mock incident entities into database and verify the map immediately draws corresponding colored hazard icons.

## Definition of Done
- [ ] Incident overlay layer implemented.
- [ ] Color-coding mapping verified.
- [ ] Popup details view functional.

## Out of Scope
- Dynamic routing recalculation based on blockages.

## Suggested commit message
`feat: implement hazard visualization layer with severity color-coding on offline map`
