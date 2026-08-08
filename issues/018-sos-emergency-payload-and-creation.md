# Issue 018: SOS Emergency Payload and Creation

## Objective
Define the SOS data model, including critical disaster parameters (location, category, people count), and implement the SOS trigger interface.

## Context
In a disaster, users need to trigger distress beacons with one tap. This issue designs the payload and UI that generates the SOS packet and stores it in the local emergency DB table.

## Scope
- Define `SosPayload` Protobuf structure.
- Refine `SosScreen.kt` and `SosViewModel.kt` in `:app`.
- Add selectors for categories (Medical, Fire, Flood, Entrapped, Injury) and group size.

## Requirements
1. The SOS payload must serialize to a tiny size (less than 80 bytes) containing: latitude, longitude, category (int), team count (int), urgency level, and timestamp.
2. Implement a safe trigger (e.g. 3-second hold or double tap) to prevent accidental SOS activations.
3. Automatically capture the latest GPS coordinates from location provider when SOS is triggered.

## Dependencies
- #007: Domain Model Definitions
- #014: Protobuf Serialization for Messaging

## Parallel Work
- Can be worked on in parallel with map layout designs.

## Acceptance Criteria
- Holding the SOS button for 3 seconds creates an SOS event.
- Coordinates, group size, and category are packed and saved to local DB.

## Testing
- Unit tests verifying the serialization size of the SOS payload.
- UI interaction tests verifying the hold duration trigger behavior.

## Definition of Done
- [ ] SOS payload defined in protobuf.
- [ ] Hold-trigger SOS button UI implemented.
- [ ] Location details attached to payload.

## Out of Scope
- Actually transmitting the broadcast over Bluetooth.

## Suggested commit message
`feat: define SOS emergency payload and implement secure hold-trigger SOS UI`
