# Issue 003: Technology and Dependency Decisions

## Objective
Evaluate and finalize the dependencies and versions for the offline maps renderer, on-device LLM runtime, database encryption, and protocol buffer serialization.

## Context
MeshAid relies on heavy-duty off-grid components (maps and AI). Selecting robust libraries (e.g., Osmdroid vs MapLibre, MediaPipe LLM vs llama.cpp) and database components (SQLCipher) is critical for performance and size constraints.

## Scope
- Choose offline map engine and local tile database structure.
- Choose on-device LLM runtime and quantized model type (1.5B/2B parameter size).
- Choose SQLCipher versions for Room DB encryption.

## Requirements
1. Compare MapLibre Native vs Osmdroid.
2. Compare MediaPipe LLM Inference vs llama.cpp.
3. Compare encryption runtimes for Room database encryption.
4. Establish Gradle dependency block variables to be added in `gradle.properties`.

## Dependencies
- #001: Existing Repository and Architecture Audit

## Parallel Work
- Can be worked on in parallel with #002.

## Acceptance Criteria
- Technology selection report finalized.
- Target library versions added to documentation.

## Testing
- Build verification tests with dummy dependencies to check for compatibility on Android API 29+.

## Definition of Done
- [ ] Technology decisions recorded.
- [ ] Dependencies chosen and documented.

## Out of Scope
- Writing implementation code or syncing dependencies in the actual app build files.

## Suggested commit message
`docs: document library selections for maps, LLM, and database security`
