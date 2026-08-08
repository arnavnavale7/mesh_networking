# Issue 004: Module and Package Structure Alignment

## Objective
Align the directory structure, package paths, and build scripts (`build.gradle.kts` files) across `:core`, `:transport`, `:mesh`, and `:app` modules.

## Context
A clean build environment ensures that multi-module compilation works seamlessly. Standardizing target SDK (e.g. API 34), min SDK (API 29), and Kotlin versions across all modules prevents classpath collision.

## Scope
- Align build settings across all modules.
- Refine root `settings.gradle.kts` and root `build.gradle.kts`.

## Requirements
1. Set minSdk = 29 and targetSdk = 34 across all build.gradle.kts modules.
2. Standardize Kotlin DSL build syntax.
3. Configure common lint and warning parameters.

## Dependencies
- #001: Existing Repository and Architecture Audit
- #002: System Architecture Specification
- #003: Technology and Dependency Decisions

## Parallel Work
- Blocking issue. Both developers must align on this before starting Phase 1.

## Acceptance Criteria
- Code builds cleanly across all modules without dependency warnings.
- Gradle sync finishes successfully.

## Testing
- Execute `./gradlew.bat clean assembleDebug` from root folder.

## Definition of Done
- [ ] Module target parameters aligned.
- [ ] Multi-module build runs cleanly.

## Out of Scope
- Code implementation or refactoring of existing class logic.

## Suggested commit message
`build: standardize target SDK, min SDK, and Kotlin versions across modules`
