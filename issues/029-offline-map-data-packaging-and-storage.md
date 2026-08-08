# Issue 029: Offline Map Data Packaging and Storage

## Objective
Establish storage paths, extraction steps, and loading protocols to render offline map tile data (MBTiles or OsmDroid zip archives).

## Context
Offline maps need local tile databases to render streets and landmarks without network connectivity. The application must load pre-packaged map tile files from `/assets` or local directories.

## Scope
- Define local directory structure for loading tiles (e.g. `/sdcard/Android/media/com.meshaid.app/maps/`).
- Create file utility classes to extract bundled offline map tile files from `/assets` to internal app storage.
- Point the Map SDK provider to load tiles exclusively from these local paths.

## Requirements
1. Implement extraction routines to copy default assets package (e.g. `chicago_emergency.mbtiles` or zip) on first launch.
2. Support loading custom offline maps from external storage to allow users to load regional data packages.
3. Configure fallback rendering (e.g. grid layout) when offline tiles are missing.

## Dependencies
- #009: User Profile and Privacy Settings
- #028: Offline Map SDK Integration

## Parallel Work
- Can be worked on in parallel with LLM packaging setups.

## Acceptance Criteria
- Bundled offline map tiles copy to device storage.
- Map screen renders detailed streets and landmarks for the offline region with zero network connectivity.

## Testing
- Enable Airplane Mode, launch the application, and verify the map details load.

## Definition of Done
- [ ] Map file extraction utilities implemented.
- [ ] Offline tile provider configured.
- [ ] Offline rendering verification passed.

## Out of Scope
- Drawing coordinate markers (handled in #030).

## Suggested commit message
`feat: implement offline map tile data extraction and file-system loading`
