# Issue 022: Bluetooth Message Relay Service

## Objective
Implement background packet relay logic that decrements TTL, drops expired packets, and forwards payloads to the next-hop node.

## Context
A mesh network depends on intermediate nodes relaying packets. If a packet is received that is not addressed to the local node, it must be stored in the relay queue, have its TTL decremented, and be sent to available peers.

## Scope
- Refine `processReceivedMessage` in `MeshRouter.kt` to handle relaying.
- Implement packet forwarding loops.
- Handle TTL decrement and packet expiration.

## Requirements
1. Decrement `ttlHops` on received packets. If it reaches 0, drop the packet.
2. Check `expiresAt` timestamp. If current time is greater than expiry, discard packet.
3. Queue relay packets in the outgoing queue and forward them over any active connections.

## Dependencies
- #016: Direct Bluetooth Messaging Flow
- #021: Mesh Routing Protocol and Topology

## Parallel Work
- Can be worked on in parallel with map database setups.

## Acceptance Criteria
- Device A sends a message to Device C (out of range).
- Device B (connected to both A and C) receives packet from A, decrements TTL, and forwards it to C.
- Device C receives message from B and verifies it originates from A.

## Testing
- Simulating a 3-node network (A - B - C) using unit tests/simulators and verifying successful transit of message from A to C.

## Definition of Done
- [ ] TTL decrement logic completed.
- [ ] Expiration filters active.
- [ ] 3-node relay transit validated.

## Out of Scope
- Store-and-forward persistence (if no nodes are connected, handled in Phase 7).

## Suggested commit message
`feat: implement multi-hop packet relaying with TTL controls and expiration drop rules`
