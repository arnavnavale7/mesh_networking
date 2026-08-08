# Issue 017: Chat UI and Message Delivery ACKs

## Objective
Refine the Chat and ChatList screens to display threads, message bubbles, message statuses, and handle delivery ACKs.

## Context
Users need visual feedback when sending messages. The interface should show status icons (Pending, Sent, Delivered) and update them when a delivery acknowledgment (ACK) is received back from the recipient.

## Scope
- Refine `ChatScreen.kt` and `ChatListScreen.kt` in `:app`.
- Hook up `ChatViewModel` to observe `MessageDao` flows.
- Implement delivery ACK logic inside `MeshRouter` (process ACK messages and update corresponding message status to DELIVERED).

## Requirements
1. Render message bubbles with different alignments for sent vs received.
2. Display status icons: clock (Pending), checkmark (Sent/Relayed), double checkmark (Delivered/ACKed).
3. Auto-scroll chat window when new messages arrive.

## Dependencies
- #015: Local Message History Persistence
- #016: Direct Bluetooth Messaging Flow

## Parallel Work
- Can be worked on in parallel with emergency SOS logic.

## Acceptance Criteria
- Chat view shows complete message logs.
- Receiving an ACK updates the message status icon immediately in the UI.

## Testing
- Send a message from Device A to Device B. Verify Device A displays a single checkmark, then a double checkmark when Device B sends back the ACK.

## Definition of Done
- [ ] Chat Compose UI polished.
- [ ] Delivery ACK payload routing implemented.
- [ ] Message status updates tested.

## Out of Scope
- Displaying maps or LLM answers in the chat view.

## Suggested commit message
`feat: implement chat screens with delivery status tracking and ACK handling`
