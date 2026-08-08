# Issue 049: AI Safety Guardrails and Fallback

## Objective
Implement input/output safety filters, append mandatory liability disclaimers, and verify canned fallback responses if the model fails.

## Context
On-device models can hallucinate. In a medical crisis, incorrect advice can be dangerous. We must establish safety boundaries, refuse non-emergency queries, append disclaimers, and fall back to hardcoded guidelines if the model output is uncertain or fails.

## Scope
- Implement a pre-post filter layer in `OfflineLlmManager.kt`.
- Bundle canned emergency text guides as fallback responses.

## Requirements
1. Refuse requests unrelated to survival, rescue, or first aid (return a canned polite redirection).
2. Append a disclaimer: "Disclaimer: Offline AI guidance. Not a doctor. Escalate to professional help."
3. If model output is blank, gibberish, or crashes, intercept the exception and load the matching local markdown guide directly.

## Dependencies
- #048: Emergency Knowledge Base Prompt Injection

## Parallel Work
- Can be worked on in parallel with local database encryption.

## Acceptance Criteria
- Queries unrelated to emergencies get redirected.
- All valid responses display the medical disclaimer at the bottom.
- Simulating LLM crash returns the raw markdown survival guide cleanly.

## Testing
- Unit tests verifying the safety filter blocks non-emergency prompts (e.g. "write a poem") and triggers fallback guides on LLM failure.

## Definition of Done
- [ ] Safety pre-filter implemented.
- [ ] Disclaimer formatter added.
- [ ] Canned fallback responses integrated.

## Out of Scope
- Syncing logs.

## Suggested commit message
`feat: implement AI safety filters, liability disclaimers, and canned fallbacks`
