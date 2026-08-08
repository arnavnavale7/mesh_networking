# Issue 066: Multi-Device Bluetooth Simulation

## Objective
Implement instrumented tests using mocked transport wrappers to simulate discovery, connection drops, and message relays across multiple nodes.

## Context
Physical multi-device testing is slow. Implementing mock transports that simulate BLE connection encounters and packet exchanges allows verifying mesh routing behaviors programmatically.

## Scope
- Implement test mocks in `:transport:api`.
- Create `MeshSimulationTest.kt` under `:app:src:androidTest`.

## Requirements
1. Implement a `MockTransport` class that simulates peer discoveries, signal changes, and connection drops.
2. Simulate a 3-node network (Node A connects to Node B, Node B connects to Node C).
3. Verify that sending a packet from A results in it arriving at C via B's relay, with TTL correctly decremented.

## Dependencies
- #022: Bluetooth Message Relay Service
- #065: Unit Testing Routing and Sync

## Parallel Work
- Can be worked on in parallel with LLM safety tasks.

## Acceptance Criteria
- Simulation test suite executes on Android emulator.
- Simulating multi-hop transmission passes successfully.

## Testing
- Run `./gradlew.bat connectedAndroidTest` to execute the simulation suite.

## Definition of Done
- [ ] MockTransport class implemented.
- [ ] Multi-hop simulation test cases verified.

## Out of Scope
- Actual BLE hardware OTA debugging.

## Suggested commit message
`test: implement MockTransport and multi-node mesh propagation simulation tests`
