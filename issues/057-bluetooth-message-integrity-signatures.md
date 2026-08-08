# Issue 057: Bluetooth Message Integrity Signatures

## Objective
Enforce cryptographic signature validation for all packet payloads received over Bluetooth.

## Context
Decentralized networks are vulnerable to sybil attacks or spoofed alerts. Verifying ECDSA signatures over packet headers and bodies ensures packets cannot be forged.

## Scope
- Integrate `CryptoManager.verify()` checks on all incoming packets in `MeshRouter`.
- Throw validation exceptions and discard messages that fail signature checks.

## Requirements
1. Sign packets on creation using the sender's private key.
2. Verify signatures in `MeshRouter` before database inserts or relays.
3. Keep track of invalid signature attempts to blacklist suspect peer addresses temporarily.

## Dependencies
- #008: Username and Cryptographic Identity Flow
- #050: Bluetooth Data Packet Protocol

## Parallel Work
- Can be worked on in parallel with map POI details UI.

## Acceptance Criteria
- Altering the byte content of a packet results in immediate validation failure.
- Tampered messages are discarded and not saved to DB or relayed.

## Testing
- Unit tests that modify a single bit of a packet payload and verify the receiver discards it.

## Definition of Done
- [ ] Signatures generated on all payloads.
- [ ] Verifier active in MeshRouter.
- [ ] Spoofed packet drop tests pass.

## Out of Scope
- Fully encrypted chat bodies (1:1 end-to-end encryption is out of scope for MVP).

## Suggested commit message
`security: enforce ECDSA signature validation for all mesh packet payloads`
