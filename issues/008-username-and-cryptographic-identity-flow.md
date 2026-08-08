# Issue 008: Username and Cryptographic Identity Flow

## Objective
Establish a secure, offline onboarding identity flow that generates ECDSA P-256 keys, stores them securely using Android Keystore, and generates a display fingerprint.

## Context
MeshAid uses username-based identity instead of centralized servers. The application must generate private/public key pairs on first start, save private keys in Android Keystore, and display a short fingerprint.

## Scope
- Integrate `CryptoManager` key generation with `OnboardingViewModel`.
- Refine onboarding process in `OnboardingScreen` to prompt user for display name, generate keys, and store them.
- Save public/private credentials securely (e.g. EncryptedSharedPreferences or raw Keystore wrapper).

## Requirements
1. Modify `restoreIdentity()` in `MeshAidApplication` to read from secured system keystore space.
2. In `OnboardingViewModel`, validate username input (length, special characters).
3. Display generated public key fingerprint to the user for verification.

## Dependencies
- #005: Hilt Dependency Injection Framework Alignment
- #007: Domain Model Definitions

## Parallel Work
- Can be worked on in parallel with #009.

## Acceptance Criteria
- First launch prompts user for name.
- Successful completion generates P-256 keys, persists keys, and redirects to Dashboard.
- Subsequent launches bypass Onboarding.

## Testing
- Verify keys are preserved across application restarts.
- Verify onboarding validation rules prevent blank usernames.

## Definition of Done
- [ ] User onboarding validation implemented.
- [ ] Keystore cryptographic key storage integrated.
- [ ] Onboarding state persisted.

## Out of Scope
- Bluetooth advertising of identity.

## Suggested commit message
`feat: secure cryptographic identity generation and persistence using Android Keystore`
