# Issue 001: Existing Repository and Architecture Audit

## Objective
Perform a complete audit of the existing codebase structures, Gradle configurations, dependencies, database entities, background service models, and UI screens to establish a solid foundation for further development.

## Context
MeshAid contains pre-implemented modules (`:core`, `:transport`, `:mesh`, `:app`). Before adding new features (offline maps, offline AI, resource synchronization), the team must map existing APIs, identify gaps, and ensure configurations are aligned across both developers' environments.

## Scope
- Inspect build files (`build.gradle.kts` files).
- Document current capabilities of `CryptoManager`, `SyncEngine`, `MeshRouter`, `BleTransport`, and `WifiDirectTransport`.
- Identify missing dependencies and SDK versions.

## Requirements
1. Document the current gradle dependencies.
2. Review the cryptographic key storage and identify the need for Keystore integration.
3. Review the current Bluetooth scanning/advertising duty cycle implementation.
4. Verify compiling/building capabilities on local machines.

## Dependencies
- None (First task in Phase 0).

## Parallel Work
- Can be worked on in parallel by both developers.

## Acceptance Criteria
- A comprehensive architectural checklist is compiled.
- Gradle build completes successfully.

## Testing
- Execute `./gradlew.bat test` to verify existing tests pass.
- Execute `./gradlew.bat assembleDebug` to verify compilation.

## Definition of Done
- [ ] Existing codebase audited.
- [ ] Build issues resolved.
- [ ] Dependencies documented.

## Out of Scope
- Modifying any Kotlin code or build scripts.

## Suggested commit message
`docs: document codebase audit and architecture gaps`
