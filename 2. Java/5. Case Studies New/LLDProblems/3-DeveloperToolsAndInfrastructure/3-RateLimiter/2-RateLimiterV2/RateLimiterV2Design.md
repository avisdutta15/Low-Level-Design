# Rate Limiter V2 -- LLD
## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Concurrency](#6-concurrency)
- [Project Structure](#project-structure)
---
## 1. Domain Notes
```
A Rate Limiter decides: "Should this request be ALLOWED or REJECTED?"

What this version adds on top of V1:
  V1: client = plain String id, one algorithm + hardcoded params for everybody.
  V2: client = ClientIdentity (id, ClientType, TierType).
      Limits come from RateLimitRule objects served by a RuleStore.
      RateLimiterFactory builds the limiter FROM THE RULE (no hardcoded defaults).

ClientIdentity   = who is calling: id + type (USER / SERVICE / IP) + tier (FREE / PREMIUM / INTERNAL).
RateLimitRule    = pure configuration: which algorithm + that algorithm's parameters.
RuleStore        = rule lookup by client identity (simulates a DB / config service).
RateLimiter      = Strategy interface: boolean tryAcquire().
  TokenBucketRateLimiter      cycle-based refill (int tokens, drift prevention)
  LeakyBucketRateLimiter      continuous leak (double water level), never bursts
  FixedWindowRateLimiter      count per fixed window, reset on boundary
  SlidingWindowLogRateLimiter queue of timestamps, exact window
RateLimiterFactory = static switch on rule.algorithm -> concrete RateLimiter.
RateLimiterService = entry point isAllowed(ClientIdentity). Caches limiters in a
  ConcurrentHashMap keyed by client.toString() = "clientType:tier".

Rule selection (RuleStore):
  ClientType.IP        -> FIXED_WINDOW, 10 requests / 1000 ms (tier ignored)
  TierType.PREMIUM     -> TOKEN_BUCKET, limit 1000, +10 tokens every 100 ms
  TierType.INTERNAL    -> TOKEN_BUCKET, limit 10000, +100 tokens every 100 ms
  TierType.FREE (else) -> TOKEN_BUCKET, limit 5, +1 token every 1000 ms

Token Bucket V2 refill is cycle-based:
  cyclesPassed = elapsedMs / refillIntervalMs   (integer division)
  tokens = min(bucketLimit, tokens + cyclesPassed * tokensToRefillPerCycle)
  lastRefillTime += cyclesPassed * refillIntervalMs   <- NOT "= now"
  The sub-cycle remainder stays for the next call, so no drift with int tokens.

Leaky Bucket uses a double water level and setting lastLeakTime = now is safe
(continuous flow, nothing is lost to rounding).

Cache-key note: the key is type + tier, not the client id. All clients sharing a
type and tier therefore share one limiter instance (one bucket per class of client).
```
---
## 2. Requirements
### Functional
1. Decide allow / reject for a request from a client
2. Client has an identity: id, client type (USER, SERVICE, IP), tier (FREE, PREMIUM, INTERNAL)
3. Limits are rule-driven: a RuleStore returns a RateLimitRule for each identity
4. Support four algorithms: Token Bucket, Leaky Bucket, Fixed Window, Sliding Window Log
5. Different clients can use different algorithms and parameters (IP -> fixed window, users -> token bucket by tier)
6. Limiter is created lazily on a client's first request and reused afterwards
### Non-Functional
1. Strategy Pattern for algorithms; adding one means a new class + a factory case
2. Rules decoupled from strategy construction (rule = data, factory = wiring)
3. O(1) time per request (sliding log is O(1) amortized, O(N) memory)
4. Thread-safe: concurrent callers, atomic check-and-update per limiter
5. RuleStore is replaceable (DB / config service) without touching the service
---
## 3. Core Entities (Top-Down)
```
RateLimiterService (entry point, per-class-of-client limiter cache)
  ├── ConcurrentHashMap<String, RateLimiter> cache      (key = "clientType:tier")
  ├── RuleStore                                          (injected; client -> rule)
  │     └── getRule(ClientIdentity) -> RateLimitRule
  ├── RateLimiterFactory                                 (static: rule -> limiter)
  │     └── create(RateLimitRule) -> RateLimiter
  ├── ClientIdentity (id, clientType, tier)
  │
  └── RateLimiter (interface -- Strategy Pattern)
        ├── TokenBucketRateLimiter        (tokensToRefillPerCycle, refillIntervalMs, bucketLimit)
        ├── LeakyBucketRateLimiter        (outflowTokens, leakIntervalMs, bucketLimit)
        ├── FixedWindowRateLimiter        (requestsAllowedPerWindow, windowSizeInMs)
        └── SlidingWindowLogRateLimiter   (requestsAllowedPerWindow, windowSizeInMs)

Enums:
  ├── RateLimitAlgorithm (TOKEN_BUCKET, LEAKY_BUCKET, FIXED_WINDOW, SLIDING_WINDOW)
  ├── ClientType (USER, SERVICE, IP)
  └── TierType (FREE, PREMIUM, INTERNAL)
```
---
## 4. Entity Details
### Changes from V1
| V1 | V2 |
|---|---|
| `RateLimitStrategy` (`allowRequest()`, `getName()`) | `RateLimiter` (`tryAcquire()`) |
| `FixedWindowCounter` | `FixedWindowRateLimiter` |
| `SlidingWindowLog` | `SlidingWindowLogRateLimiter` |
| `TokenBucket` (continuous, double tokens) | `TokenBucketRateLimiter` (cycle-based, int tokens) |
| `LeakyBucket(capacity, requestsPerSecond)` | `LeakyBucketRateLimiter(outflowTokens, leakIntervalMs, bucketLimit)` |
| `SlidingWindowCounter` | dropped |
| `RateLimitAlgorithm`: FIXED_WINDOW, SLIDING_WINDOW_LOG, SLIDING_WINDOW_COUNTER, TOKEN_BUCKET, LEAKY_BUCKET | TOKEN_BUCKET, LEAKY_BUCKET, FIXED_WINDOW, SLIDING_WINDOW |
| `RateLimiterFactory.create(RateLimitAlgorithm)` with hardcoded params | `RateLimiterFactory.create(RateLimitRule)` |
| `RateLimiterService(RateLimitAlgorithm)`, `allowRequest(String clientId)`, `totalClients()` | `RateLimiterService(RuleStore)`, `isAllowed(ClientIdentity)` |
| (none) | `ClientIdentity`, `ClientType`, `TierType`, `RateLimitRule`, `RuleStore` |
### ClientIdentity
| Field / Method | Description |
|---|---|
| `String id` | Unique client identifier (e.g. `user_123`, `192.168.1.1`) |
| `ClientType clientType` | USER, SERVICE, IP |
| `TierType tier` | FREE, PREMIUM, INTERNAL |
| `getId()`, `getClientType()`, `getTier()` | Read-only accessors (immutable object) |
| `toString()` | Returns `clientType + ":" + tier`, e.g. `USER:FREE`. Used as the cache key |
### RateLimitRule
Mutable configuration object (setters), filled by RuleStore and read by RateLimiterFactory.
| Field | Used By |
|---|---|
| `RateLimitAlgorithm algorithm` | All: selects which strategy to create |
| `int tokensToRefillPerCycle` | TokenBucket |
| `int refillIntervalMs` | TokenBucket |
| `int bucketLimit` | TokenBucket, LeakyBucket |
| `int requestsAllowedPerWindow` | FixedWindow, SlidingWindow |
| `int windowSizeInMs` | FixedWindow, SlidingWindow |
| `int outflowTokens` | LeakyBucket |
| `int leakIntervalMs` | LeakyBucket |
### RuleStore
| Method | Description |
|---|---|
| `RateLimitRule getRule(ClientIdentity)` | IP clients get FIXED_WINDOW 10 / 1000 ms. Otherwise a switch on tier: PREMIUM (TOKEN_BUCKET 1000, 10 per 100 ms), INTERNAL (TOKEN_BUCKET 10000, 100 per 100 ms), default FREE (TOKEN_BUCKET 5, 1 per 1000 ms) |
Each call builds a new rule object. In production this reads from a DB or config service.
### RateLimiterFactory
| Method | Description |
|---|---|
| `static RateLimiter create(RateLimitRule rule)` | Switch on `rule.getAlgorithm()`. TOKEN_BUCKET -> `TokenBucketRateLimiter(tokensToRefillPerCycle, refillIntervalMs, bucketLimit)`. LEAKY_BUCKET -> `LeakyBucketRateLimiter(outflowTokens, leakIntervalMs, bucketLimit)`. FIXED_WINDOW -> `FixedWindowRateLimiter(requestsAllowedPerWindow, windowSizeInMs)`. SLIDING_WINDOW -> `SlidingWindowLogRateLimiter(requestsAllowedPerWindow, windowSizeInMs)` |
### RateLimiterService
| Field / Method | Description |
|---|---|
| `ConcurrentHashMap<String, RateLimiter> cache` | One limiter per `clientType:tier` key |
| `RuleStore ruleStore` | Injected rule source |
| `boolean isAllowed(ClientIdentity client)` | Look up (or lazily create) the limiter, then `tryAcquire()` |
### RateLimiter (interface)
| Method | Description |
|---|---|
| `boolean tryAcquire()` | true = allowed (and capacity consumed), false = rejected |
### TokenBucketRateLimiter
| Field | Description |
|---|---|
| `tokensToRefillPerCycle`, `refillIntervalMs`, `bucketLimit` | Config (final) |
| `int tokens` | Starts at `bucketLimit` (full bucket) |
| `long lastRefillTime` | Start of the last accounted cycle |
| `Object lock` | Guards tokens + lastRefillTime |
`tryAcquire()`: `refill()`, then if `tokens > 0` decrement and return true, else false.
`refill()`: `elapsed = now - lastRefillTime`; if `elapsed >= refillIntervalMs`, `cyclesPassed = elapsed / refillIntervalMs`, add `cyclesPassed * tokensToRefillPerCycle` capped at `bucketLimit`, advance `lastRefillTime` by `cyclesPassed * refillIntervalMs`.
### LeakyBucketRateLimiter
| Field | Description |
|---|---|
| `outflowTokens`, `leakIntervalMs`, `maxBucketCapacity` | Leak rate = `outflowTokens / leakIntervalMs` per ms; capacity = `bucketLimit` |
| `double currentWaterLevel` | Starts at 0 (empty) |
| `long lastLeakTime` | Last drain time |
`tryAcquire()`: `leak()`, then if `currentWaterLevel + 1 <= maxBucketCapacity` add 1 and return true, else false (overflow).
`leak()`: drain `elapsedMs * leakRatePerMs`, floor the level at 0, set `lastLeakTime = now`.
### FixedWindowRateLimiter
| Field | Description |
|---|---|
| `requestsAllowedPerWindow`, `windowSizeInMs` | Config |
| `int requestsMade`, `long windowStartTime` | Current window state |
`tryAcquire()`: if `now - windowStartTime >= windowSizeInMs` start a new window (`windowStartTime = now`, `requestsMade = 0`); allow if `requestsMade < requestsAllowedPerWindow`.
### SlidingWindowLogRateLimiter
| Field | Description |
|---|---|
| `requestsAllowedPerWindow`, `windowSizeInMs` | Config |
| `Queue<Long> requestTimestamps` | LinkedList of accepted request times |
`tryAcquire()`: poll timestamps older than `windowSizeInMs`; allow if queue size `< requestsAllowedPerWindow` and add `now`.
### Patterns
| Pattern | Where | Why |
|---|---|---|
| Strategy | `RateLimiter` + 4 implementations | Swap algorithms without touching the service |
| Simple Factory | `RateLimiterFactory.create(rule)` | One place maps rule -> concrete limiter |
| Configuration object | `RateLimitRule` | Decouples parameters from construction logic |
| Repository / lookup | `RuleStore` | Rules can come from a DB or config service |
| Lazy per-key cache | `RateLimiterService.cache` | Create a limiter only when first needed |
| Dependency injection | `RateLimiterService(RuleStore)` | Test with a different rule source |
---
## 5. Interaction Flows
### Flow A: First request from a FREE user
```
1. Request arrives with ClientIdentity(id="user_123", type=USER, tier=FREE)
2. RateLimiterService.isAllowed(client):
   a. key = client.toString() -> "USER:FREE"
   b. cache.get(key) -> null (first request)
   c. ruleStore.getRule(client) -> RateLimitRule{TOKEN_BUCKET, limit=5, 1 token / 1000 ms}
   d. RateLimiterFactory.create(rule) -> new TokenBucketRateLimiter(1, 1000, 5)
   e. cache.putIfAbsent(key, limiter); if another thread won, use its limiter
   f. limiter.tryAcquire() -> true (bucket starts full: 5 -> 4)
3. Later requests hit the cached limiter directly (step b returns non-null).
```
### Flow B: Rule selection for the three demo clients
```
user_123      USER / FREE      -> key USER:FREE      -> TOKEN_BUCKET cap 5,    +1 / 1000 ms
user_999      USER / PREMIUM   -> key USER:PREMIUM   -> TOKEN_BUCKET cap 1000, +10 / 100 ms
192.168.1.1   IP   / FREE      -> key IP:FREE        -> FIXED_WINDOW 10 req / 1000 ms
```
`Main` runs these three scenarios and prints `true` for each (first request is always allowed).
### Flow C: Token bucket drift prevention (worked example)
```
refillIntervalMs = 1000, tokensToRefillPerCycle = 5, lastRefillTime = 0, 2500 ms elapse
cyclesPassed = 2500 / 1000 = 2
tokensToAdd  = 2 * 5 = 10
lastRefillTime += 2 * 1000 -> 2000   (500 ms remainder carries over)
At t = 3000: elapsed = 1000 -> one more full cycle. With "= now" that 500 ms would be lost.
```
### Flow D: Leaky bucket (worked example)
```
outflowTokens = 10, leakIntervalMs = 1000 (0.01 per ms), capacity = 5, water = 0
5 rapid requests -> water 5 (all allowed). 6th: water + 1 = 6 > 5 -> rejected.
After 300 ms: drain 300 * 0.01 = 3 -> water 2, next request allowed.
```
---
## 6. Concurrency
| Component | Mechanism | Why |
|---|---|---|
| Limiter cache | `ConcurrentHashMap` | Thread-safe lookup per key |
| Lazy creation | `get` then `putIfAbsent` | Two threads on the same new key: one limiter wins, the loser discards its own and uses the winner's |
| Each RateLimiter | `synchronized (lock)` on a private `Object` | Check + update (refill, consume, window reset) is atomic per instance |
| RuleStore / Factory / ClientIdentity | Stateless or immutable | No shared mutable state |
```
Different keys do not contend: each limiter has its own lock.
One key (e.g. all USER:FREE traffic) serializes on that limiter's lock.
Time is read inside the lock (System.currentTimeMillis()), so refill/leak math is consistent.
```
### Project Structure
```
RateLimiterV2/
├── pom.xml
├── RateLimiterV2Design.md
└── src/main/java/com/lld/ratelimiterv2/
    ├── Main.java
    ├── enums/
    │   ├── RateLimitAlgorithm.java
    │   ├── ClientType.java
    │   └── TierType.java
    ├── strategy/
    │   ├── RateLimiter.java                    (interface)
    │   ├── TokenBucketRateLimiter.java         (cycle-based refill)
    │   ├── LeakyBucketRateLimiter.java         (continuous leak)
    │   ├── FixedWindowRateLimiter.java
    │   └── SlidingWindowLogRateLimiter.java
    └── entities/
        ├── ClientIdentity.java
        ├── RateLimitRule.java
        ├── RuleStore.java
        ├── RateLimiterFactory.java
        └── RateLimiterService.java
```
