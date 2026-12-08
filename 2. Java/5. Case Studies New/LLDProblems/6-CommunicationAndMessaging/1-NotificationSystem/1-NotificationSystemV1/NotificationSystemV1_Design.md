# Notification System V1 — Basic Pipeline

> Full design document with class diagrams, sequence diagrams, and code snippets: see [NotificationSystemV3_Design.md](../3-NotificationSystemV3/NotificationSystemV3_Design.md) → sections **V1 — Basic Pipeline** and **V1 Limitations**.

## Summary

V1 implements the basic notification pipeline:

1. **NotificationService** calls `NotificationDispatcher.dispatch(notification)`
2. **Dispatcher** looks up user's preferred channels from `UserPreferenceService`
3. For each preferred channel, creates the channel via **Factory** and calls `send()`
4. If `send()` returns false, retries up to `maxRetries` times (hardcoded in dispatcher)

## Packages

| Package | Classes |
|---------|---------|
| `entities` | Notification |
| `enums` | ChannelType |
| `channel` | NotificationChannel (interface), EmailChannel, SmsChannel, PushChannel, FlakyEmailChannel, NotificationChannelFactory |
| `preference` | UserPreference, UserPreferenceService |
| `dispatcher` | NotificationDispatcher |
| `service` | NotificationService, AsyncNotificationService |

## Key Design Decisions

- **Factory Pattern**: `NotificationChannelFactory` creates channel instances from `ChannelType` enum
- **Thread-safe preferences**: `ConcurrentHashMap` for safe concurrent access
- **Async support**: `CompletableFuture.runAsync()` for non-blocking delivery
- **Retry**: Hardcoded loop in dispatcher — simple but inflexible (addressed in V2)

## Limitations

- Hardcoded retry logic — same retry count and behavior for all channels
- No message templates — messages are raw strings
- No opt-out — users can only choose channels, can't temporarily disable one
