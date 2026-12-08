# PubSub System V2 -- Pull-Based (Log) Model

## What Changed from V1

V2 shifts from push to pull, inspired by Kafka's design.

| Aspect | V1 (Push) | V2 (Pull) |
|--------|-----------|-----------|
| Delivery trigger | `publish()` pushes immediately | `publish()` appends to log; subscriber calls `poll()` |
| Message storage | None -- fire and forget | Append-only `List<Message>` per topic |
| Subscriber pace | Forced by publisher | Self-controlled via offset |
| Replay capability | No | Yes (reset offset to 0) |
| Subscriber method | `onMessage(Message)` | `onMessages(List<Message>)` -- batch |

## Core Entities

Same as V1, with these changes:

| Entity | Change |
|--------|--------|
| **Topic** | Now an append-only log with `append()` and `read(offset)` |
| **Subscriber** | `onMessages(List<Message>)` -- receives a batch per poll |
| **MessageBroker** | Manages per-subscriber offsets; has `poll()` instead of push delivery |

## Offset Storage

```
offsets = {
    S1 -> { "Sports" -> 3, "News" -> 0 },
    S2 -> { "Sports" -> 4, "News" -> 2 }
}
```

Two-level `ConcurrentHashMap`: subscriber -> topic -> current read position.

## Flow

```
Publisher.publish("Sports", msg)
  -> MessageBroker.publish() -> Topic.append(msg)   // just stores

Subscriber calls poll():
  broker.poll("Sports", s1)
    -> Topic.read(offset=0)
         -> returns messages[0..N], newOffset
    -> s1.onMessages(batch)
    -> offset updated to newOffset
```

## Limitations

- No replay API (offset only moves forward)
- No filtering (subscriber gets everything)
- No delivery guarantees (fire-and-forget)
