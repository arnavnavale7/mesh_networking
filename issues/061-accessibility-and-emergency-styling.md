# Issue 061: Accessibility and Emergency Styling

## Objective
Implement dynamic font scaling support, high-contrast dark modes, and larger click targets across all screens to ensure emergency usability.

## Context
During emergencies, visibility might be low and users might have shaky hands. Ensuring large touch targets and high-contrast color choices satisfies accessibility guidelines.

## Scope
- Refine app theme definitions in `Theme.kt` and `Color.kt` under `:app:ui:theme`.
- Apply accessibility modifiers (content descriptions, min click sizes) to Compose buttons and forms.

## Requirements
1. Enforce minimum touch targets of 48x48 dp for all interactive elements.
2. Select high-contrast colors (conforming to WCAG AA contrast ratio of 4.5:1).
3. Ensure elements resize appropriately when system font scale is altered.

## Dependencies
- #059: Emergency Dashboard UX

## Parallel Work
- Can be worked on in parallel with testing setups.

## Acceptance Criteria
- App UI scales and remains readable at 150% system font scale.
- TalkBack reader parses and announces screen names and primary actions.

## Testing
- Verify contrast ratios using Accessibility Scanner tool.
- Verify elements resizing with system settings modifications.

## Definition of Done
- [ ] High-contrast color palette updated.
- [ ] Minimum touch targets applied.
- [ ] Content descriptions configured.

## Out of Scope
- Creating new layout screens.

## Suggested commit message
`ui: implement high-contrast colors, larger touch targets, and Accessibility modifiers`
