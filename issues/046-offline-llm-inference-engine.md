# Issue 046: Offline LLM Inference Engine

## Objective
Implement the local LLM wrapper class that manages model loading, executes inference on background threads, and handles memory-related crashes.

## Context
Inference blocks the calling thread and uses significant CPU/GPU. The app must execute inference asynchronously and catch memory errors without crashing the main application.

## Scope
- Create `OfflineLlmManager.kt` under a new `:mesh:ai` or `:core:ai` package.
- Wrap model load and inference execution inside a custom CoroutineDispatcher (limited to 1 or 2 threads).
- Implement try-catch-recovery wrappers.

## Requirements
1. Initialize the runtime engine asynchronously.
2. Execute prompt queries inside `Dispatchers.Default` (or a dedicated single-threaded dispatcher).
3. If memory allocation fails, release resources, throw `LlmException`, and revert to canned offline rules.

## Dependencies
- #045: Model Packaging and Resource Constraints

## Parallel Work
- Can be worked on in parallel with Bluetooth meshing reliability.

## Acceptance Criteria
- Asynchronous prompt execution completes without blocking the UI.
- Catching an OutOfMemoryError releases model weights and returns a structured error response.

## Testing
- Unit tests validating response generation times and memory exception recovery.

## Definition of Done
- [ ] OfflineLlmManager wrapper implemented.
- [ ] Thread pool dispatcher configured.
- [ ] Exception-handling and resource releasing verified.

## Out of Scope
- Creating the chat UI elements.

## Suggested commit message
`feat: implement OfflineLlmManager with background thread execution and memory recovery`
