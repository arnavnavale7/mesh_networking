# Issue 064: Background Process Death Recovery

## Objective
Implement state restoration for the foreground service (`MeshService`) and ensure pending outbound packets resume after OS-initiated process death.

## Context
Android kills background services when system memory runs low. The application must restore the active mesh state, reload unsent messages, and restart tracking sensors when the service restarts.

## Scope
- Refine lifecycle states in `MeshService.kt` and `MainActivity.kt`.
- Query and reload `PENDING` outbox logs from `MessageDao` on startup.

## Requirements
1. Start `MeshService` as `START_STICKY` so the system automatically restarts it if killed.
2. Persist dynamic tracking states (e.g. actively tracking user, SOS active state) inside SharedPreferences to recover states on restart.
3. Automatically trigger queue transmission checks immediately on reboot.

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #026: Deferred Message Delivery Retry

## Parallel Work
- Can be worked on in parallel with testing suites.

## Acceptance Criteria
- Simulating process kill restarts the background service.
- Active states (e.g. SOS active) are restored on boot.
- Outbound queue transmission resumes immediately.

## Testing
- Execute `adb shell am kill com.meshaid.app` during active mesh tasks, and verify that the foreground service restarts and resumes queue transmission.

## Definition of Done
- [ ] START_STICKY configuration active.
- [ ] Active state flags persisted and restored.
- [ ] Outbound transmission re-trigger verified.

## Out of Scope
- Re-triggering user login.

## Suggested commit message
`fix: enforce foreground service auto-restart and outbox state recovery after process death`
