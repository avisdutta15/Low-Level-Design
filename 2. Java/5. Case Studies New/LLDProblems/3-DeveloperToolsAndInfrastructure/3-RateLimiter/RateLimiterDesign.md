# Rate Limiter — LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Five Strategies](#3-five-strategies)
- [4. V1 — Simple Per-Client Rate Limiting](#4-v1--simple-per-client-rate-limiting)
- [5. V2 — Tier-Based Rate Limiting](#5-v2--tier-based-rate-limiting)
- [6. Token Bucket: V1 vs V2 Refill Logic](#6-token-bucket-v1-vs-v2-refill-logic)
- [7. Concurrency](#7-concurrency)
- [8. Interview Flow](#8-interview-flow)

---

## 1. Problem Statement

Design a rate limiter with pluggable algorithms supporting per-client isolation and thread-safe concurrent access.

V1: Simple — all clients get the same algorithm with hardcoded defaults.
V2: Tier-based — different rules per client identity (type + tier), rule-driven factory.

---

## 2. Domain Notes

```
A Rate Limiter decides: "Should this request be ALLOWED or REJECTED?"
Each client gets their own limiter instance — isolated counters.
Per-client limiters cached in ConcurrentHashMap.

Five algorithms — all implement a common interface:
  Fixed Window Counter   — simplest, boundary burst problem
  Sliding Window Log     — most accurate, memory-heavy
  Sliding Window Counter — hybrid, good balance
  Token Bucket           — allows bursts, steady refill, industry standard
  Leaky Bucket           — never bursts, fixed output rate
```

---

## 3. Five Strategies

### Fixed Window Counter
```
Divide time into fixed windows (e.g., 1s intervals).
Count requests per window. If count >= limit → reject.
On new window → reset count to 0.

Problem: 5 requests at 0:59 + 5 at 1:01 = 10 in 2 seconds (limit is 5/sec).
  Boundary burst: two windows' worth of requests in quick succession.

Complexity: O(1) time, O(1) memory.
```

### Sliding Window Log
```
Store timestamp of every request in a Queue/LinkedList.
On new request:
  Remove all timestamps older than window (cutoff = now - windowMs)
  If remaining count < limit → allow + add timestamp
  Else → reject

Accurate — no boundary burst. But stores every timestamp.
Complexity: O(1) amortized (cleanup per request), O(N) memory (N = max requests).
```

### Sliding Window Counter
```
Hybrid: weighted average of previous window + current window.
  elapsedRatio = (now - windowStart) / windowMs
  estimatedCount = previousCount × (1 - elapsedRatio) + currentCount

Smoother than fixed window, less memory than log.
Complexity: O(1) time, O(1) memory.
```

### Token Bucket
```
Bucket holds tokens (capacity = burst size). Refilled over time.
Each request consumes 1 token. Empty → reject.

V1 (continuous):  tokensToAdd = elapsed × refillRate
V2 (cycle-based): cyclesPassed = elapsed / interval, tokensToAdd = cycles × tokensPerCycle

Allows bursts up to capacity, then rate-limited.
Used by AWS API Gateway, Stripe, most production systems.
Complexity: O(1) time, O(1) memory.
```

### Leaky Bucket
```
Requests add "water" to a bucket. Water leaks at a fixed rate.
If adding would overflow → reject.
NEVER allows bursts — output always at steady rate.

leakRatePerMs = outflowTokens / leakIntervalMs
waterToDrain = elapsedMs * leakRatePerMs
waterLevel = max(0, waterLevel - waterToDrain)

Good for: traffic shaping, network throttling, steady-state enforcement.
Complexity: O(1) time, O(1) memory.
```

### Comparison

| | Fixed Window | Sliding Log | Sliding Counter | Token Bucket | Leaky Bucket |
|---|---|---|---|---|---|
| Accuracy | Boundary burst | Exact | Approximate | Burst + steady | No burst |
| Memory | O(1) | O(N) | O(1) | O(1) | O(1) |
| Time | O(1) | O(1) amortized | O(1) | O(1) | O(1) |
| Burst handling | Double at boundary | No burst | Smoother | Controlled burst | Never — fixed output |
| Use case | Simple APIs | Exact enforcement | Balance | API gateways | Traffic shaping |

### Token Bucket vs Leaky Bucket
```
Token Bucket:
  - Starts full. Consumes tokens on request. Refills over time.
  - ALLOWS bursts up to capacity, then rate-limited.

Leaky Bucket:
  - Starts empty. Requests add water. Water leaks at fixed rate.
  - NEVER allows bursts — output always at steady rate.
```

---

## 4. V1 — Simple Per-Client Rate Limiting

### Core Entities

```
RateLimiterService (per-client management)
  ├── ConcurrentHashMap<String, RateLimitStrategy> clientLimiters
  ├── RateLimitAlgorithm algorithm          (enum — which strategy to use)
  ├── allowRequest(clientId) → boolean      (cache miss → Factory.create())
  │
  ├── RateLimiterFactory (static switch)
  │     └── create(RateLimitAlgorithm) → RateLimitStrategy
  │
  └── RateLimitStrategy (interface — Strategy Pattern)
        ├── FixedWindowCounter(maxRequests, windowMs)
        ├── SlidingWindowLog(maxRequests, windowMs)
        ├── SlidingWindowCounter(maxRequests, windowMs)
        ├── TokenBucket(maxTokens, tokensPerSecond)        (continuous refill)
        └── LeakyBucket(capacity, requestsPerSecond)

Enums:
  └── RateLimitAlgorithm (FIXED_WINDOW, SLIDING_WINDOW_LOG, SLIDING_WINDOW_COUNTER,
                           TOKEN_BUCKET, LEAKY_BUCKET)
```

### RateLimiterFactory (V1)
```
Static factory with a switch on the enum. Hardcoded defaults.

  create(FIXED_WINDOW)          → new FixedWindowCounter(10, 1000)
  create(SLIDING_WINDOW_LOG)    → new SlidingWindowLog(10, 1000)
  create(SLIDING_WINDOW_COUNTER)→ new SlidingWindowCounter(10, 1000)
  create(TOKEN_BUCKET)          → new TokenBucket(10, 5)
  create(LEAKY_BUCKET)          → new LeakyBucket(10, 5)
```

### RateLimiterService (V1)
```
Constructor takes RateLimitAlgorithm enum.
On allowRequest(clientId):
  1. cache.get(clientId) → limiter
  2. If null → RateLimiterFactory.create(algorithm) → putIfAbsent → use winner
  3. limiter.allowRequest()

All clients get the same algorithm with the same params.
Simple, but no differentiation by client type or tier.
```

### V1 Token Bucket — Continuous Refill
```
Refill uses continuous rate: double tokens, double refillRate (per ms).

refill():
  elapsed = now - lastRefillTime
  tokensToAdd = elapsed * refillRate
  tokens = min(maxTokens, tokens + tokensToAdd)
  lastRefillTime = now          ← sets to now (no remainder tracking)

Simple, but drifts over time.
  If refill happens 2500ms late with 1 token/sec rate:
    tokensToAdd = 2500 * 0.001 = 2.5 tokens added
    lastRefillTime = now → the fractional part is handled by double precision
  Works well enough for most cases. Drift is negligible at ms granularity.
```

### V1 Project Structure
```
_20_RateLimiter/
├── enums/
│   └── RateLimitAlgorithm.java
├── strategy/
│   ├── RateLimitStrategy.java         (interface)
│   ├── FixedWindowCounter.java
│   ├── SlidingWindowLog.java
│   ├── SlidingWindowCounter.java
│   ├── TokenBucket.java               (continuous refill)
│   └── LeakyBucket.java
├── entities/
│   ├── RateLimiterFactory.java        (static switch)
│   └── RateLimiterService.java        (per-client, enum-based)
├── Main.java
└── RateLimiter_Design.md
```

---

## 5. V2 — Tier-Based Rate Limiting

### What Changed from V1

```
V1:
  - Client = plain string (userId)
  - Same algorithm + params for everyone
  - RateLimiterFactory.create(enum) with hardcoded defaults
  - Continuous-rate TokenBucket (double tokens)

V2:
  - ClientIdentity (id, clientType, tier) — richer client model
  - RateLimitRule — config object decoupled from strategy creation
  - RuleStore — tier-based rule lookup (simulates DB/config service)
  - RateLimiterFactory.create(rule) — params come from the rule, not hardcoded
  - Cycle-based TokenBucket (int tokens, discrete refill intervals, drift prevention)
  - No Supplier/lambda — interview-friendly
```

### Core Entities

```
RateLimiterService (per-client management, ConcurrentHashMap cache)
  ├── RuleStore (tier-based rule lookup — simulates DB)
  │     └── returns RateLimitRule
  ├── RateLimiterFactory (static: Rule → RateLimiter)
  ├── ClientIdentity (id, clientType, tier)
  │
  └── RateLimiter (interface — Strategy Pattern)
        ├── TokenBucketRateLimiter (cycle-based refill, drift prevention)
        ├── LeakyBucketRateLimiter (continuous leak, no bursts)
        ├── FixedWindowRateLimiter (reset on window boundary)
        └── SlidingWindowLogRateLimiter (timestamp queue)

Enums:
  ├── RateLimitAlgorithm (TOKEN_BUCKET, LEAKY_BUCKET, FIXED_WINDOW, SLIDING_WINDOW)
  ├── ClientType (USER, SERVICE, IP)
  └── TierType (FREE, PREMIUM, INTERNAL)
```

### ClientIdentity

| Field | Description |
|---|---|
| `String id` | Unique client identifier |
| `ClientType clientType` | USER, SERVICE, IP |
| `TierType tier` | FREE, PREMIUM, INTERNAL |
| `toString()` | Returns "clientType:tier" — used as cache key |

### RateLimitRule

| Field | Used By |
|---|---|
| `RateLimitAlgorithm algorithm` | All — selects which strategy to create |
| `int tokensToRefillPerCycle` | TokenBucket |
| `int refillIntervalMs` | TokenBucket |
| `int bucketLimit` | TokenBucket, LeakyBucket |
| `int requestsAllowedPerWindow` | FixedWindow, SlidingWindow |
| `int windowSizeInMs` | FixedWindow, SlidingWindow |
| `int outflowTokens` | LeakyBucket |
| `int leakIntervalMs` | LeakyBucket |

### RuleStore

```
getRule(ClientIdentity) → RateLimitRule

Example rules:
  IP client       → FixedWindow, 10 req/sec
  FREE tier       → TokenBucket, 5 capacity, 1 token/1000ms
  PREMIUM tier    → TokenBucket, 1000 capacity, 10 tokens/100ms
  INTERNAL tier   → TokenBucket, 10000 capacity, 100 tokens/100ms

In production: backed by DB or config service.
Here: hardcoded for demonstration.
```

### RateLimiterFactory (V2)

```
create(RateLimitRule) → RateLimiter

Reads rule.algorithm to pick the strategy class.
Passes rule's params to the strategy constructor.
No hardcoded defaults — everything comes from the rule.
```

### RateLimiterService (V2)

```
Constructor takes RuleStore (injected).
On isAllowed(ClientIdentity):
  1. key = client.toString() → "USER:FREE"
  2. cache.get(key) → limiter
  3. If null → ruleStore.getRule(client) → RateLimiterFactory.create(rule) → cache
  4. limiter.tryAcquire()
```

### Interaction Flow

```
1. Request arrives with ClientIdentity(id="user_123", type=USER, tier=FREE)

2. RateLimiterService.isAllowed(client):
   a. key = client.toString() → "USER:FREE"
   b. cache.get(key) → null (first request)
   c. ruleStore.getRule(client) → RateLimitRule{TOKEN_BUCKET, limit=5, 1 token/1000ms}
   d. RateLimiterFactory.create(rule) → new TokenBucketRateLimiter(1, 1000, 5)
   e. cache.putIfAbsent(key, limiter)
   f. limiter.tryAcquire() → true (bucket starts full with 5 tokens)

3. Subsequent requests hit the cached limiter directly (step b returns non-null).
```

### V2 Project Structure

```
_20_RateLimiterV2/
├── enums/
│   ├── RateLimitAlgorithm.java
│   ├── ClientType.java
│   └── TierType.java
├── strategy/
│   ├── RateLimiter.java              (interface)
│   ├── TokenBucketRateLimiter.java   (cycle-based refill)
│   ├── LeakyBucketRateLimiter.java   (continuous leak)
│   ├── FixedWindowRateLimiter.java
│   └── SlidingWindowLogRateLimiter.java
├── entities/
│   ├── ClientIdentity.java
│   ├── RateLimitRule.java
│   ├── RuleStore.java
│   ├── RateLimiterFactory.java
│   └── RateLimiterService.java
├── Main.java
└── RateLimiterV2_Design.md
```

---

## 6. Token Bucket: V1 vs V2 Refill Logic

```
V1 — Continuous Rate:
  refillRate = tokensPerSecond / 1000.0   (per ms, double)
  tokensToAdd = elapsed * refillRate
  tokens = min(maxTokens, tokens + tokensToAdd)
  lastRefillTime = now

V2 — Cycle-Based:
  cyclesPassed = (int)(elapsedMs / refillIntervalMs)
  tokensToAdd = cyclesPassed * tokensToRefillPerCycle
  tokens = min(bucketLimit, tokens + tokensToAdd)
  lastRefillTime += cyclesPassed * refillIntervalMs    ← NOT set to now

Why the difference matters — Time Drift Prevention:
  refillIntervalMs = 1000, elapsed = 2500ms

  V1: tokensToAdd = 2500 * 0.005 = 12.5 → lastRefillTime = now
      Works because double absorbs the fraction.

  V2: cyclesPassed = 2, tokensToAdd = 2 * 5 = 10
      lastRefillTime += 2000 → remainder 500ms carries to next call
      If we set lastRefillTime = now, those 500ms are lost.
      Over many calls with int tokens, this drift compounds.

Rule of thumb:
  double tokens + continuous rate → lastRefillTime = now is fine
  int tokens + discrete cycles   → must preserve remainder
```

### Leaky Bucket — Why lastLeakTime = now IS Safe

```
Leaky bucket uses double for water level — continuous flow.
  waterToDrain = elapsedMs * leakRatePerMs → always a double calculation
  No discrete cycles, no remainder to lose.
  Setting lastLeakTime = now doesn't lose precision.

Token Bucket V2 uses int tokens with discrete cycles.
  Must preserve the sub-cycle remainder to avoid drift.
```

---

## 7. Concurrency

### Both Versions

| Component | Mechanism | Why |
|---|---|---|
| Per-client cache | ConcurrentHashMap | Thread-safe per-client lookup |
| putIfAbsent | Atomic insert | Race: two threads, same new client → only one limiter wins |
| Each strategy | synchronized (lock) | Per-instance: check + update is atomic |

```
Different clients don't contend — each has their own lock.
Same client's limiter has one lock — serializes requests for that client.
ConcurrentHashMap handles the map-level concurrency.
```

---

## 8. Interview Flow

```
1. "Rate limiter: allow or reject based on request rate"
2. Five strategies — explain tradeoffs:
   Fixed Window (simple, boundary burst)
   Sliding Log (accurate, memory-heavy)
   Sliding Counter (hybrid)
   Token Bucket (burst + steady, industry standard)
   Leaky Bucket (no burst, traffic shaping)
3. Per-client: ConcurrentHashMap<clientId, strategy>
4. V1: Static factory with enum switch, hardcoded defaults
   V2: RuleStore → RateLimitRule → Factory → per-tier config
5. Token Bucket deep dive:
   V1: continuous rate (double)
   V2: cycle-based (int), drift prevention via remainder tracking
6. Concurrency: synchronized per strategy instance, ConcurrentHashMap for client map
7. Scaling: Redis + Lua script for distributed rate limiting (mention)
```
