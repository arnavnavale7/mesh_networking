# Issue 028: Offline Map SDK Integration

## Objective
Integrate the offline-capable map library (Osmdroid or MapLibre Native) into the project and implement a basic Map composable view.

## Context
MeshAid needs map rendering without internet. Integrating a suitable map engine that works completely offline using cached local tile packets is the first step toward off-grid situational awareness.

## Scope
- Add Map library dependency to `:app` and `:core` build configurations.
- Create `MapScreen.kt` using Jetpack Compose AndroidView bindings.
- Load a basic offline map UI with zoom and pan controls.

## Requirements
1. Configure Map SDK permissions in `AndroidManifest.xml` (Storage read/write if using external storage).
2. Wrap map rendering engine inside a Compose-friendly AndroidView.
3. Configure default offline-safe parameters (disable online network tile downloads).

## Dependencies
- #003: Technology and Dependency Decisions
- #005: Hilt Dependency Injection Framework Alignment

## Parallel Work
- Can be worked on in parallel with Bluetooth messaging refinements.

## Acceptance Criteria
- Map screen displays zoom controls and scale indicators.
- Panning and zooming gestures function correctly on the blank map surface.

## Testing
- Verify that map loads without crashing and responds to touch gestures.

## Definition of Done
- [ ] Map SDK dependency integrated.
- [ ] Compose wrapper AndroidView implemented.
- [ ] Online requests disabled in SDK settings.

## Out of Scope
- Loading actual geographic map details (handled in #029).

## Suggested commit message
`build: integrate Map SDK dependencies and implement basic MapScreen Compose wrapper`
