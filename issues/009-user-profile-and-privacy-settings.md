# Issue 009: User Profile and Privacy Settings

## Objective
Implement a Settings screen with toggles for discovery visibility, location fuzzing, and profile/data wiping.

## Context
Privacy controls are critical for emergency operations. Disabling visible tags or wiping cached chat histories must be possible without server connection.

## Scope
- Implement a Settings compose UI.
- Bind settings fields (discoverability, location accuracy fuzzer, data clear) to persistent storage (Datastore or EncryptedSharedPreferences).

## Requirements
1. Toggle for "Visible to nearby peers" (controls BLE advertising).
2. Toggle for "Fuzz location sharing" (adds Gaussian offset to coordinates).
3. "Wipe all local data" button that deletes Room databases, Keystore entries, and restarts application.

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #008: Username and Cryptographic Identity Flow

## Parallel Work
- Can be worked on in parallel with Bluetooth issues in Phase 3.

## Acceptance Criteria
- Settings view allows modifications.
- Clicking "Wipe" clears databases and launches onboarding screen.

## Testing
- Unit test verification that data wiping clears Room DB files and key structures.

## Definition of Done
- [ ] Profile Settings UI implemented.
- [ ] Data wipe actions functional.
- [ ] Preferences saved.

## Out of Scope
- Actually configuring the BLE advertising interval based on these switches (handled in Phase 3).

## Suggested commit message
`feat: implement user settings screen with local data wiping and privacy switches`
