# PubSub System V1 -- Push-Based Model

## What It Does

V1 implements the classic push-based Pub-Sub pattern. When a publisher sends a message to a topic, the broker immediately delivers it to all subscribers registered on that topic.

## Core Entities

| Entity | Responsibility |
|--------|---------------|
| **Message** | Immutable data carrier: topic name, payload, timestamp |
| **Topic** | Named channel with a set of subscribers. Iterates and pushes on publish |
| **Subscriber** | Abstract contract -- `onMessage(Message)` |
| **ConsoleSubscriber** | Prints received messages to stdout |
| **MessageBroker** | Singleton coordinator -- manages topics and subscriptions |
| **Publisher** | Thin wrapper that delegates to the broker |

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| `CopyOnWriteArraySet` for subscribers | Snapshot-safe iteration -- safe even if add/remove happens mid-delivery |
| `ConcurrentHashMap` for topics | Thread-safe topic registration without explicit locking |
| Static holder singleton | Lazy, thread-safe, no synchronized block needed |
| Abstract `Subscriber` | Open for extension -- plug in any delivery mechanism |

## Flow

```
Publisher.publish("Sports", msg)
  -> MessageBroker.publish("Sports", msg)
       -> Topic.publish(msg)
             -> s1.onMessage(msg)  // immediate push
             -> s2.onMessage(msg)  // immediate push
```

## Limitations

- Synchronous delivery: slow subscribers block the next one
- No replay: once delivered, messages are gone
- No backpressure: subscribers cannot control consumption rate
