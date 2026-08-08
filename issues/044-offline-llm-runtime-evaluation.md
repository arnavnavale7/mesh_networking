# Issue 044: Offline LLM Runtime Evaluation

## Objective
Evaluate and benchmark available on-device LLM runtimes (MediaPipe LLM Inference API vs llama.cpp android wrapper) to select the engine for MeshAid.

## Context
Running AI offline on mobile devices is resource-constrained. We must benchmark performance (time-to-first-token, memory footprint, thermal load) on target devices to select the runtime library.

## Scope
- Set up a test runner module under `:scratch` to test both MediaPipe LLM Inference and llama.cpp runtimes.
- Measure RAM usage, initialization delays, and inference speed.

## Requirements
1. Compare runtimes on Android API 29+ devices with at least 4GB RAM.
2. Establish thresholds: time-to-first-token < 3 seconds, memory consumption < 1.2GB.
3. Verify support for CPU and GPU acceleration configurations.

## Dependencies
- #003: Technology and Dependency Decisions

## Parallel Work
- Can be worked on in parallel with map data packaging.

## Acceptance Criteria
- Evaluation report added to documentation.
- Selected runtime library dependencies integrated into build configuration files.

## Testing
- Build compile checks verifying selected LLM library links without gradle build errors.

## Definition of Done
- [ ] Runtimes benchmarked.
- [ ] Report completed.
- [ ] Build dependencies registered.

## Out of Scope
- Actually packaging models or writing chatbot interfaces.

## Suggested commit message
`build: integrate selected on-device LLM runtime dependencies after evaluation`
