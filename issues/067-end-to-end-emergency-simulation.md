# Issue 067: End-to-End Emergency Simulation

## Objective
Establish a structured testing script to verify all core features (identity, messaging, SOS, maps, AI, and volunteering) on physical devices in a simulated off-grid environment.

## Context
MeshAid is designed for extreme disaster conditions. The final backlog validation requires testing on physical Android hardware with all internet access disabled to ensure real-world utility.

## Scope
- Create an offline validation guide `docs/testing/emergency_scenario.md`.
- Formulate test scenarios (e.g. "Trigger SOS while out-of-range", "Send chat through intermediate volunteer node").

## Requirements
1. The test script must require two physical devices running with Airplane Mode active.
2. Step 1: Initialize identities on both devices offline.
3. Step 2: Establish BLE sync and confirm chat exchanges.
4. Step 3: Trigger an SOS broadcast on A and verify A's coordinates show up on B's map.
5. Step 4: Submit offline query to AI assistant and verify first aid response formatting.

## Dependencies
- #017: Chat UI and Message Delivery ACKs
- #020: Emergency Alert Routing and Notifications
- #031: Map Interaction and Caching
- #043: Volunteer Matching and Lifecycle
- #049: AI Safety Guardrails and Fallback
- #066: Multi-Device Bluetooth Simulation

## Parallel Work
- Blocking issue for release preparations.

## Acceptance Criteria
- Complete execution of the simulation scripts succeeds.
- No network requests are generated during the scenario.

## Testing
- Execute all steps in the physical testing script and document results.

## Definition of Done
- [ ] Emergency scenario script created.
- [ ] Physical dual-device validation completed.
- [ ] Gaps reported and resolved.

## Out of Scope
- Automating physical device handshakes in emulator.

## Suggested commit message
`test: document offline end-to-end emergency simulation guidelines`
