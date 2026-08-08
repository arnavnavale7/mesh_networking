# Issue 036: Create Incident Report Flow

## Objective
Implement the UI input form, location binding, and signature routines to create hazard reports.

## Context
When a user encounters a hazard (e.g. road blocked by a fallen tree), they must be able to document it locally. This form captures details, binds GPS coordinates, signs the envelope, and persists the record.

## Scope
- Create `IncidentReportScreen.kt` and `IncidentReportViewModel.kt` in `:app`.
- Incorporate input validation and geolocation hooks.
- Sign the incident payload using `CryptoManager`.

## Requirements
1. Form inputs: hazard dropdown, severity selector, text description, optional photo placeholder.
2. Auto-fetch current coordinates (with manual map adjustment option).
3. Generate and sign the envelope payload locally using user keys.

## Dependencies
- #008: Username and Cryptographic Identity Flow
- #030: GPS Location and Tracking
- #035: Hazard Incident Report Schema

## Parallel Work
- Can be worked on in parallel with help request creation screens.

## Acceptance Criteria
- Form successfully validates inputs.
- Clicking "Report" inserts the signed event into the local DB.

## Testing
- Verify validation logic denies submissions with missing category or coordinate fields.

## Definition of Done
- [ ] Reporting form UI complete.
- [ ] Signature generation integrated.
- [ ] Database insertion validated.

## Out of Scope
- Bluetooth transmission code (handled in #037).

## Suggested commit message
`feat: implement hazard reporting UI form and signature creation flow`
