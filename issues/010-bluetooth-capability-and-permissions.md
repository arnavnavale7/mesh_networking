# Issue 010: Bluetooth Capability and Permissions

## Objective
Implement dynamic detection of BLE / Wi-Fi Direct hardware states and handle runtime permission requests on Android API 29-34.

## Context
MeshAid cannot function without Bluetooth and Wi-Fi Direct permissions. The app must detect if radios are off, check permissions (scan, advertise, connect, location), and guide the user to enable them.

## Scope
- Refine permission checking logic in `OnboardingViewModel` and `OnboardingScreen`.
- Implement background state listeners to detect when Bluetooth/GPS gets toggled off mid-operation.

## Requirements
1. Request permissions dynamically: `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`, `ACCESS_FINE_LOCATION`, and `NEARBY_WIFI_DEVICES` (on Android 13+).
2. Show descriptive explanation prompts if the user denies permissions.
3. Detect when system Bluetooth is disabled and display an system notification or dashboard banner.

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #008: Username and Cryptographic Identity Flow

## Parallel Work
- Can be worked on in parallel with database/identity tasks.

## Acceptance Criteria
- Device capability is audited at launch.
- Dynamic permission request popups trigger sequentially.
- If Bluetooth is turned off, the dashboard displays "Bluetooth Disabled" banner.

## Testing
- Verify behavior when permissions are denied vs allowed.
- Verify warning banners show when Bluetooth or Location is toggled off manually in system settings.

## Definition of Done
- [ ] Runtime permissions logic complete.
- [ ] Radio state warning UI implemented.

## Out of Scope
- Actually implementing scanning/advertising code.

## Suggested commit message
`feat: implement dynamic runtime permissions and hardware state listeners for off-grid radios`
