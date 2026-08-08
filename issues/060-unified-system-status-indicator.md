# Issue 060: Unified System Status Indicator

## Objective
Implement a persistent system status bar that visualizes active BLE, Wi-Fi Direct, GPS, and battery states across all screens.

## Context
Users must know if their radios or GPS location is active. A persistent indicator bar provides feedback about connection states and battery levels.

## Scope
- Create a reusable Compose component `SystemStatusBar.kt` in `:app:ui:screens`.
- Include it in the main scaffold of the application.

## Requirements
1. Show icons for: Bluetooth status (Scanning, Connected, Off), Wi-Fi Direct state, GPS tracking accuracy, and Battery mode (Low Power, Normal).
2. Display the count of currently connected 1-hop peers.
3. Automatically update color states (e.g. Red if Bluetooth is disabled, Yellow if GPS accuracy is low).

## Dependencies
- #010: Bluetooth Capability and Permissions
- #030: GPS Location and Tracking
- #059: Emergency Dashboard UX

## Parallel Work
- Can be worked on in parallel with database optimization.

## Acceptance Criteria
- Status bar displays at the top/bottom of the main screen template.
- Toggling Bluetooth off updates the icon status in real-time.

## Testing
- Verify icons update in response to simulated radio and battery level changes.

## Definition of Done
- [ ] StatusBar widget implemented.
- [ ] Radio state listeners hooked up.
- [ ] Color notifications active.

## Out of Scope
- Direct settings shortcuts inside the bar.

## Suggested commit message
`feat: implement persistent system status indicator for radios, GPS, and battery`
