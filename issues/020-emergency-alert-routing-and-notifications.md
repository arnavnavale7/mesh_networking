# Issue 020: Emergency Alert Routing and Notifications

## Objective
Implement high-priority background routing and notification handlers for incoming SOS distress packets.

## Context
Emergency signals must be noticed immediately. If the app is in the background, receiving an SOS must trigger a high-priority push notification and wake the screen to alert the user of nearby danger.

## Scope
- Refine background message listener in `MeshRouter` to detect incoming SOS type.
- Implement system notifications using `NotificationManager` with high priority channels.
- Implement fullscreen distress alert popup capability.

## Requirements
1. Configure notification channel with `IMPORTANCE_HIGH` to make sound/vibrate when SOS arrives.
2. Relayed SOS messages must be injected into the front of the output message queues.
3. Automatically launch an alert overlay if the device is active.

## Dependencies
- #010: Bluetooth Capability and Permissions
- #019: SOS Distress Broadcast Flooding

## Parallel Work
- Can be worked on in parallel with local database expansions.

## Acceptance Criteria
- App backgrounded on Device B receives A's BLE SOS broadcast.
- Device B plays an emergency audio alert and displays a persistent notification with A's username and distance.

## Testing
- Simulate background reception of SOS packet and check if high-priority notification triggers.

## Definition of Done
- [ ] High-priority notification channel configured.
- [ ] Emergency alert screen triggered.
- [ ] Background routing for SOS packets completed.

## Out of Scope
- Interactive mapping of SOS coordinates (handled in Phase 8).

## Suggested commit message
`feat: implement background high-priority notification alerts for incoming SOS packets`
