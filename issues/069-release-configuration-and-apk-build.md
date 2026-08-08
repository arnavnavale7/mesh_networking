# Issue 069: Release Configuration and APK Build

## Objective
Configure Proguard/R8 optimization rules, set up signed release build variants, and validate APK assembly.

## Context
Production APKs must be optimized for size. Shrinking binary files is critical when bundling quantized models and maps. Configuring proguard rules prevents optimization tools from removing reflection-based protobuf classes.

## Scope
- Refine `proguard-rules.pro` files.
- Configure signing configs in `:app/build.gradle.kts`.
- Validate upgrade paths from debug to release builds.

## Requirements
1. Add Proguard rule exemptions for kotlinx-serialization, Protobuf, and the selected map/LLM runtimes.
2. Reduce final APK delivery size (excluding model weights) below 50MB.
3. Configure release build variant to run obfuscation.

## Dependencies
- #004: Module and Package Structure Alignment
- #068: Battery Consumption and Memory Audit

## Parallel Work
- Can be worked on in parallel with documentation tasks.

## Acceptance Criteria
- Release build compiles without errors.
- Resulting APK installs and launches successfully on test devices.

## Testing
- Execute `./gradlew.bat assembleRelease` and run size analyzer.
- Test APK installation on clean devices.

## Definition of Done
- [ ] Proguard rules finalized.
- [ ] Obfuscated release build compiles.
- [ ] APK installation verified.

## Out of Scope
- Uploading APK to Google Play Store.

## Suggested commit message
`build: configure Proguard rules and setup signed release build variant`
