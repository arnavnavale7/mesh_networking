# Issue 062: Permission and Radio State Recovery

## Objective
Implement runtime recovery handlers to manage user-revoked permissions or radio closures mid-operation.

## Context
If a user manually disables Bluetooth or Location in system quick-settings while the app is in the background, the background scanning service must adapt without crashing or consuming infinite loops.

## Scope
- Implement safety checks inside `BleTransport` and `WifiDirectTransport`.
- Create user prompt overlays to request restoration of states.

## Requirements
1. Intercept `SecurityException` when calling BLE scans or location updates.
2. If exceptions occur or states change, pause discovery queues and show prompt dialogs to re-enable permissions.
3. Automatically resume background scanning when services are restored.

## Dependencies
- #010: Bluetooth Capability and Permissions
- #030: GPS Location and Tracking

## Parallel Work
- Can be worked on in parallel with testing suites.

## Acceptance Criteria
- Toggling off Bluetooth while scanning is active pauses scanning loops safely.
- Turning Bluetooth back on resumes scanning immediately.

## Testing
- Verify stability by repeatedly enabling/disabling Bluetooth and Location settings during active mesh sessions.

## Definition of Done
- [ ] Security exceptions handled.
- [ ] Auto-resume listeners implemented.
- [ ] Dialog prompts configured.

## Out of Scope
- Wiping user database records.

## Suggested commit message
`fix: handle revoked runtime permissions and enforce radio state auto-recovery`
