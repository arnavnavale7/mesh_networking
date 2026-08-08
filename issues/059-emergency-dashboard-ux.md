# Issue 059: Emergency Dashboard UX

## Objective
Implement the main application dashboard with large controls and minimal navigation depth to assist users in crisis situations.

## Context
In a disaster, users are under stress. The home dashboard must present quick shortcuts to critical functions (SOS, Map, Chat, AI) and ensure the screen requires low cognitive load to navigate.

## Scope
- Create `DashboardScreen.kt` in `:app`.
- Provide direct action links to other screens (Chat, Map, AI, SOS).

## Requirements
1. The dashboard must feature a high-contrast layout optimized for sunlight readability.
2. Provide a prominent SOS section at the top.
3. Show shortcut tiles with clear status labels (e.g. "AI Assistant (Offline)", "Nearby Users (3 in range)").

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #009: User Profile and Privacy Settings

## Parallel Work
- Can be worked on in parallel with reliability managers.

## Acceptance Criteria
- Dashboard loads as the post-onboarding entry screen.
- Main shortcuts link to target screens.

## Testing
- Verify click triggers navigate to correct screen tabs.

## Definition of Done
- [ ] Dashboard layout implemented.
- [ ] Shortcuts wired to navigation.

## Out of Scope
- Map details rendering.

## Suggested commit message
`feat: implement high-contrast emergency dashboard screen with direct action tiles`
