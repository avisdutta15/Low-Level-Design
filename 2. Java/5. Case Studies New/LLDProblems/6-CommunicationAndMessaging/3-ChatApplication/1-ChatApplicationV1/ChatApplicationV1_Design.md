# Chat System V1 -- Basic Pipeline

## Problem Statement

A chat application enables real-time communication between users through text-based messages. It supports one-on-one and group messaging.

## Functional Requirements

- Support one-on-one and group messaging
- Allow users to view their complete chat history
- Treat messages as immutable -- once sent, cannot be edited or deleted
- Ensure message ordering is preserved

## Core Entities

| Entity | Responsibility |
|--------|---------------|
| **Message** | Immutable data unit -- carries SenderId, Content, Timestamp |
| **User** | Participant with a callback for real-time message delivery |
| **Chat** (abstract) | Base class -- holds participants, history, and sendMessage logic |
| **OneOnOneChat** | DM between exactly 2 users, deterministic chatId |
| **GroupChat** | Multi-user chat with dynamic membership (add/remove) |
| **ChatService** | Central coordinator -- manages users, chats, and message routing |

## Relationships

```
ChatService
    |-> User registry (ConcurrentHashMap<String, User>)
    |-> Chat registry (ConcurrentHashMap<String, Chat>)
            |-> OneOnOneChat : Chat
            |-> GroupChat : Chat
                    |-> participants (List of Users)
                    |-> history (append-only List of Messages)

Flow:
  chatService.sendMessage(chatId, senderId, content)
    |-> Chat.sendMessage(sender, content)
          |-> new Message(senderId, content)      [immutable]
          |-> history.add(message)                 [append-only, under lock]
          |-> for each participant -> onMessageReceived(chatId, message)
```

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Immutable `Message` | Thread-safe, satisfies "no edit/delete" requirement |
| Append-only `history` | Preserves ordering, no accidental deletion |
| `synchronized` on history append | Serializes concurrent sends to maintain order |
| Abstract `Chat` class | Open for extension -- DM, group, future channel types |
| Deterministic DM chatId | Sorted user IDs ensure one DM per pair (idempotent creation) |
| `onMessageReceived` callback | Push-based real-time delivery (simulates WebSocket) |
| `ConcurrentHashMap` in service | Thread-safe user/chat registration |

## V1 Limitations

- **`participants` is not thread-safe**: `ArrayList` races with concurrent `addMember` + `sendMessage` iteration
- **Iteration outside lock**: `for-each` over participants can crash if `addMember`/`removeMember` happens concurrently
- **`contains` check unsynchronized**: Races with membership changes
- **`synchronized` blocks readers**: `getHistory` and `sendMessage` cannot proceed concurrently

These issues are addressed in V2.
