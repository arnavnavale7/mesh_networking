# Issue 039: Help Request Data Model and Flow

## Objective
Define local database tables for help requests and implement the request creation UI.

## Context
When offline, users need a way to declare specific help requests (e.g. food, water, medical help) that can be carried and broadcast by passing devices.

## Scope
- Refine `HelpRequestEntity` and `HelpRequestDao` in `:core`.
- Implement `HelpRequestCreationScreen.kt` and view model in `:app`.

## Requirements
1. Support request details: category (Food, Water, Medicine, Shelter, Rescue), urgency level, number of people affected, location, description, and status.
2. Sign the request payload using the sender's private key.
3. Automatically attach current coordinates and calculate default expiration bounds (e.g. 72 hours).

## Dependencies
- #008: Username and Cryptographic Identity Flow
- #030: GPS Location and Tracking

## Parallel Work
- Can be worked on in parallel with incident reporting.

## Acceptance Criteria
- Request form validates input fields correctly.
- Clicking submit creates a signed envelope, saving it to local DB.

## Testing
- Verify validation logic works.
- Unit test database queries for inserting and loading help requests.

## Definition of Done
- [ ] Database entities configured.
- [ ] UI request form implemented.
- [ ] Payload signing integrated.

## Out of Scope
- Bluetooth broadcasting code (handled in #040).

## Suggested commit message
`feat: implement help request data models and creation UI flow`
