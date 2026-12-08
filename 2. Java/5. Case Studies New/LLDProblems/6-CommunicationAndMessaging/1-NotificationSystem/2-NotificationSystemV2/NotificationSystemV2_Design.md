# Notification System V2 — Retry Strategy Pattern

> Full design document with class diagrams, sequence diagrams, and code snippets: see [NotificationSystemV3_Design.md](../3-NotificationSystemV3/NotificationSystemV3_Design.md) → sections **V2 — Retry Strategy Pattern** and **V2 Limitations**.

## Summary

V2 extracts retry logic from the dispatcher into a **Strategy Pattern**. Each channel type gets its own retry policy:

- **Email** → `ExponentialBackoffRetryPolicy` (transient server failures)
- **SMS** → `SimpleRetryPolicy` (fast network, just try again)
- **Push** → `NoRetryPolicy` (real-time, stale pushes are useless)

The dispatcher no longer knows *how* to retry — it only calls `policy.execute()`.

## What Changed from V1

| Aspect | V1 | V2 |
|--------|----|----|
| Retry logic | Hardcoded `for` loop in dispatcher | `RetryPolicy` strategy per channel |
| Retry behavior | Same for all channels | Different per channel type |
| Adding new retry | Edit dispatcher code | Add new `RetryPolicy` implementation |
| Dispatcher responsibility | Knows *how* to retry | Only calls `policy.execute()` |

## New Package: `retry`

| Class | Description |
|-------|-------------|
| `RetryPolicy` (interface) | `boolean execute(BooleanSupplier action, String context)` |
| `NoRetryPolicy` | Try once, done |
| `SimpleRetryPolicy` | Retry N times, no delay |
| `ExponentialBackoffRetryPolicy` | Retry with increasing delays (50ms, 100ms, 200ms, ...) |

## Limitations

- No message templates — messages are still raw strings
- No opt-out — users can choose channels but can't temporarily disable one
- No per-channel message customization
