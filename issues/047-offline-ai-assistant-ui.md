# Issue 047: Offline AI Assistant UI

## Objective
Implement the Jetpack Compose chat interface for the AI assistant, showing loading, generating, and completed states.

## Context
Users need a clean conversational interface to query the offline AI. Since on-device generation can take several seconds, clear status indicators are vital to prevent users from repeating actions.

## Scope
- Create `AiAssistantScreen.kt` and `AiAssistantViewModel.kt` in `:app`.
- Support rendering streaming tokens if supported, or display a distinct generation progress indicator.

## Requirements
1. Interface layout: scrollable chat log, prompt suggestions (First Aid, Evacuation, Safe Water), and prompt text input.
2. Disable the input field and display a "Generating response…" loader while the LLM is running.
3. Persist AI conversation history locally (so users can review past instructions).

## Dependencies
- #015: Local Message History Persistence
- #046: Offline LLM Inference Engine

## Parallel Work
- Can be worked on in parallel with map POI details UI.

## Acceptance Criteria
- AI assistant UI opens.
- Submitting a query updates the message feed, shows loading indicator, and renders response text.

## Testing
- Verify that user inputs are disabled during active generation phase.
- Verify screen updates when generation completes.

## Definition of Done
- [ ] AI assistant screen implemented.
- [ ] Loader indicators active.
- [ ] Chat history persistence configured.

## Out of Scope
- Prompt context injection (handled in #048).

## Suggested commit message
`feat: implement offline AI assistant chat UI screen with active loading states`
