# Issue 033: Resource Visualization on Map

## Objective
Render emergency resource pins on the offline map screen using custom category-specific icons.

## Context
Visualizing rescue assets helps users find safety quickly. Shelters, medical centers, and food sites should be clearly distinguished using colored pins and icons.

## Scope
- Refine `MapScreen.kt` and `MapViewModel.kt`.
- Create marker overlay layers representing resource locations.
- Map custom icons for Shelters (tent), Medical (cross), Food (basket), and Water (droplet).

## Requirements
1. Query resources in the active viewport area from `ResourceDao`.
2. Convert coordinates and place overlays dynamically.
3. Cluster nearby resource pins at low zoom levels to prevent screen clutter.

## Dependencies
- #031: Map Interaction and Caching
- #032: Offline Resource Database

## Parallel Work
- Can be worked on in parallel with volunteer status UI screens.

## Acceptance Criteria
- Map displays resource icons in their correct coordinates.
- Moving the viewport updates visible pins according to bounding box parameters.

## Testing
- Verify that icons load and match their assigned categories.
- Zoom out and confirm markers cluster.

## Definition of Done
- [ ] Overlay rendering active.
- [ ] Category-specific icons loaded.
- [ ] Viewport filter query implemented.

## Out of Scope
- Direct route navigation (handled in #034).

## Suggested commit message
`feat: render emergency resource pins with category icons on the offline map`
