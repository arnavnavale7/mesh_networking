# Issue 056: Local Database Encryption

## Objective
Secure the local Room database (`MeshAidDatabase`) using SQLCipher encryption with runtime-derived keys.

## Context
If a device is lost or captured in a crisis, sensitive location logs and chat histories must not be readable in plaintext from the storage partition.

## Scope
- Integrate SQLCipher library in `:core` and `:app`.
- Update `DatabaseModule.kt` to build the database factory using SQLCipher support.

## Requirements
1. Configure SQLite database factory to require a passkey.
2. Derive database encryption key dynamically from user PIN/passphrase or Keystore-backed secrets.
3. Handle database decryption failures by prompting user to input credentials again.

## Dependencies
- #006: Room Database Schema Expansion
- #008: Username and Cryptographic Identity Flow

## Parallel Work
- Can be worked on in parallel with bluetooth protocol definitions.

## Acceptance Criteria
- Database initialization completes using SQLCipher.
- Attempting to inspect database files using third-party SQLite readers returns encrypted binary data.

## Testing
- Verify database read/write actions continue working seamlessly with SQLCipher active.
- Verify opening db file with a wrong key fails with SQLException.

## Definition of Done
- [ ] SQLCipher dependency integrated.
- [ ] Password derivation module implemented.
- [ ] Read/write verification tests pass.

## Out of Scope
- Network server transport encryption.

## Suggested commit message
`security: integrate SQLCipher to encrypt local Room database instances`
