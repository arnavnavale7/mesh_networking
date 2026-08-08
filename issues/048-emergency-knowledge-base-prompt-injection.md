# Issue 048: Emergency Knowledge Base Prompt Injection

## Objective
Design and implement system prompt templates and inject local, verified emergency guidance files (first aid, safety rules) into the LLM context.

## Context
In a disaster, the AI must provide correct instructions (e.g. how to treat a burn or perform CPR). Injecting structured local context files before executing the LLM ensures correct and actionable answers.

## Scope
- Create structured system prompts and knowledge files under `:core:assets/kb/`.
- Implement a context injection compiler in `OfflineLlmManager` that matches query keywords to local context sections.

## Requirements
1. Compile markdown survival guides (earthquake, fire, flood, cyclone, first aid) into static files.
2. If query contains keywords (e.g. "bleed", "fracture", "cpr"), append matching survival guide text as context.
3. System prompt instructions: "You are an emergency assistant. Provide short, bulleted, actionable steps. Avoid conversational fluff."

## Dependencies
- #046: Offline LLM Inference Engine

## Parallel Work
- Can be worked on in parallel with online sync features.

## Acceptance Criteria
- Queries regarding first aid return responses that contain details directly matching the injected context guides.

## Testing
- Unit tests verifying the keyword context extractor pulls correct guides for given queries.

## Definition of Done
- [ ] Emergency context markdown assets created.
- [ ] Context matcher code implemented.
- [ ] Prompt templates integrated.

## Out of Scope
- Medical liability disclaimers (handled in #049).

## Suggested commit message
`feat: implement local emergency knowledge base and keyword-context prompt injection`
