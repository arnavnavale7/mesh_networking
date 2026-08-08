# Issue 015: Local Message History Persistence

## Objective
Refine the `MessageDao` Room queries to store, retrieve, and expose reactive streams of conversation threads to the UI.

## Context
All messages must be saved locally. The database should support querying conversations by peer fingerprint and expose real-time flows so Jetpack Compose screens update immediately when messages arrive.

## Scope
- Refine `MessageDao.kt` and `MessageEntity.kt` in `:core`.
- Add SQL queries for listing active threads (unique peer list with last message preview).
- Implement reactive `Flow<List<MessageEntity>>` for individual chats.

## Requirements
1. Implement `getMessagesForPeer(peerFingerprint: String): Flow<List<MessageEntity>>` query.
2. Implement thread list queries with details sorted by date.
3. Add status columns (PENDING, SENT, DELIVERED) to track packet states.

## Dependencies
- #006: Room Database Schema Expansion

## Parallel Work
- Can be worked on in parallel with Bluetooth connection manager features.

## Acceptance Criteria
- Inserting a message updates the corresponding Chat Flow instantly.
- Threads compile and display correctly.

## Testing
- Room database instrumentation tests verifying message retrieval order and thread mapping.

## Definition of Done
- [ ] Message queries implemented in Room.
- [ ] Conversation thread flows tested.

## Out of Scope
- Map markers database operations.

## Suggested commit message
`db: implement MessageDao queries for conversation threads and reactive updates`
