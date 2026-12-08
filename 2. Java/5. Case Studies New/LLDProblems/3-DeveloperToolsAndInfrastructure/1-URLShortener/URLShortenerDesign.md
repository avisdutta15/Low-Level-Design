# URL Shortener -- LLD
## Table of Contents
- [1. Domain Notes](#1-domain-notes)
- [2. Requirements](#2-requirements)
- [3. Core Entities (Top-Down)](#3-core-entities-top-down)
- [4. Entity Details](#4-entity-details)
- [5. Interaction Flows](#5-interaction-flows)
- [6. Concurrency](#6-concurrency)
---
## 1. Domain Notes
```
A URLShortenerService maps long URLs to short codes and redirects back.
A ShortURL holds: code, longUrl, userId, createdAt, expiresAt (nullable = no expiry),
  clickCount (AtomicInteger).
Code generation is the key design decision -- three pluggable strategies (Strategy Pattern):
  CounterBase62Generator: AtomicLong counter -> base62 encode.
    Unique by construction, O(1), sequential (predictable).
  RandomBase62Generator: random 6-char base62 string.
    Unpredictable, needs a collision check.
  HashBasedGenerator: MD5(url) -> first 8 bytes as long -> base62 -> first 6 chars.
    Idempotent (same URL, same code), collisions possible.
Base62 alphabet: 0-9, a-z, A-Z. 6 chars = 62^6 = ~56 billion codes.
Dedup: shortening a URL that already has a live code returns the existing ShortURL.
Custom alias: user picks the code; rejected if already taken. Not passed through the generator.
TTL: optional per URL (minutes). ttl null or <= 0 means no expiry.
  Lazy eviction: expiry is checked on resolve, expired entries are removed then.
Analytics: clickCount is incremented atomically on every successful resolve.
Resolve returns null for unknown, deleted or expired codes.
```
---
## 2. Requirements
### Functional
1. Shorten a long URL into a short code (base URL `https://short.ly/`)
2. Resolve a short code back to the long URL
3. Return the same code when the same long URL is shortened again (dedup)
4. Custom alias: user-chosen code, rejected if taken
5. Optional per-URL TTL with lazy expiry on resolve
6. Click analytics per short URL
7. Delete a short URL
8. List all URLs of a user
9. Pluggable code generation (counter, random, hash)
10. Empty or blank URL / alias is rejected
### Non-Functional
1. Thread-safe for concurrent shorten / resolve
2. O(1) shorten, resolve, delete (hash map lookups)
3. Collision-safe: retry up to 10 times, then fail
4. Extensible -- new generators without touching the service
---
## 3. Core Entities (Top-Down)
```
URLShortenerService (orchestrator -- shorten, shortenWithAlias, resolve, delete, stats)
  |-- ConcurrentHashMap<String, ShortURL> codeToUrl     (code -> ShortURL)
  |-- ConcurrentHashMap<String, String> longToCode      (longUrl -> code, for dedup)
  |-- CodeGenerator (strategy interface)                <-- Strategy Pattern
  |     |-- CounterBase62Generator  (AtomicLong -> base62)
  |     |-- RandomBase62Generator   (random 6 chars)
  |     +-- HashBasedGenerator      (MD5 -> base62, 6 chars)
  +-- ShortURL (code, longUrl, userId, createdAt, expiresAt, AtomicInteger clickCount)
```
---
## 4. Entity Details
### ShortURL
| Field/Method | Description |
|---|---|
| `String code` | Short code (final) |
| `String longUrl` | Original URL (final) |
| `String userId` | Owner (final) |
| `LocalDateTime createdAt` | Set to now in the constructor |
| `LocalDateTime expiresAt` | Nullable. null = never expires |
| `AtomicInteger clickCount` | Starts at 0 |
| `isExpired() -> boolean` | `expiresAt != null && now.isAfter(expiresAt)` |
| `incrementClicks() -> int` | Atomic increment, returns the new count |
| `getClickCount() -> int` | Current count |
### CodeGenerator (interface)
| Method | Description |
|---|---|
| `generate(String longUrl) -> String` | Return a candidate code for the URL |
### CounterBase62Generator
| Field/Method | Description |
|---|---|
| `AtomicLong counter` | Starts at 100000 so codes are at least 3 chars |
| `generate(longUrl)` | `incrementAndGet()` then `encode(id)` |
| `encode(long) -> String` | Repeated `% 62`, `/ 62`, append char, reverse |
```
Guaranteed unique: every call gets a distinct number, so no collision check is needed.
First codes: 100001 -> "q0V", 100002 -> "q0W", ...
```
### RandomBase62Generator
| Field/Method | Description |
|---|---|
| `CODE_LENGTH = 6` | Code length |
| `generate(longUrl)` | 6 chars, each `BASE62.charAt(ThreadLocalRandom.current().nextInt(62))` |
### HashBasedGenerator
| Field/Method | Description |
|---|---|
| `generate(longUrl)` | MD5 of UTF-8 bytes; first 8 bytes folded into a long; negated if negative; base62 encode; first 6 chars |
| `encode(long) -> String` | Same as counter encode, but `0` encodes to `"0"` |
```
Idempotent: the same URL always yields the same candidate.
Only 6 base62 chars (~36 bits) are kept, so different URLs can collide.
```
### URLShortenerService
| Field/Method | Description |
|---|---|
| `ConcurrentHashMap<String, ShortURL> codeToUrl` | Primary store |
| `ConcurrentHashMap<String, String> longToCode` | Reverse index for dedup |
| `CodeGenerator generator` | Injected strategy |
| `BASE_URL`, `MAX_RETRY = 10` | Constants |
| `shorten(longUrl, userId, Long ttlMinutes) -> ShortURL` | Dedup, generate with retry, store |
| `shorten(longUrl, userId) -> ShortURL` | Overload with no TTL |
| `shortenWithAlias(longUrl, userId, customCode, ttlMinutes) -> ShortURL` | Reject blank or taken alias, store |
| `resolve(code) -> String` | Lookup, lazy TTL check, count click, return long URL or null |
| `delete(code) -> boolean` | Remove from both maps |
| `getStats(code) -> ShortURL` | Lookup without counting a click |
| `getUrlsForUser(userId) -> List<ShortURL>` | Scan values by userId |
| `totalUrls() -> int` | Size of `codeToUrl` |
### Design Patterns
| Pattern | Where | Why |
|---|---|---|
| **Strategy** | `CodeGenerator` (counter, random, hash) | Swap code generation without changing the service |
| **Lazy Eviction** | TTL check in `resolve` | No background sweeper; expired entries are removed on access |
---
## 5. Interaction Flows
### Shorten
```
1. If longUrl is null/blank -> throw "URL cannot be empty"
2. Dedup: longToCode.get(longUrl) -> if its ShortURL exists and is not expired, return it
3. Loop up to MAX_RETRY (10):
     candidate = generator.generate(longUrl)
     if candidate not in codeToUrl -> use it, stop
     else print collision message and retry
4. No code after 10 tries -> throw "Failed to generate unique code..."
5. expiresAt = now + ttlMinutes if ttlMinutes != null and > 0, else null
6. Create ShortURL, put in codeToUrl and longToCode
```
### Resolve (Redirect)
```
1. codeToUrl.get(code) -> null if absent
2. If expired -> remove from both maps, print "expired, removed", return null
3. incrementClicks() (atomic)
4. Return longUrl
```
### Custom Alias
```
1. Blank alias -> throw "Custom code cannot be empty"
2. Alias already in codeToUrl -> throw "Code '<alias>' already taken"
3. Create ShortURL with the alias, put in both maps
```
### Delete
```
1. codeToUrl.remove(code) -> false if it was absent
2. longToCode.remove(removed.longUrl), return true
```
### Worked example (Main demo, counter generator)
```
shorten(example.com/..., "alice")  -> q0V
shorten(google.com/..., "bob")     -> q0W
shorten(github.com/..., "alice")   -> q0X
resolve("q0V") x3                  -> clickCount(q0V) = 3
shorten(example.com/..., "alice")  -> Dedup, returns q0V
shortenWithAlias(myportfolio.com, "alice", "my-site") -> my-site
shortenWithAlias(other.com, "bob", "my-site")         -> "Code 'my-site' already taken"
shorten(temp-link.com, "bob", 0)   -> ttl 0 means no expiry, gets q0Y
new ShortURL("exp123", ..., now - 1 min).isExpired()  -> true
delete("q0W") -> true; resolve("q0W") -> null
getUrlsForUser("alice") -> q0V, q0X, my-site
100 shorten calls on a 10-thread pool -> 100 stored, no corruption
```
---
## 6. Concurrency
| Component | Mechanism | Why |
|---|---|---|
| `CounterBase62Generator.counter` | `AtomicLong` | Lock-free unique ID generation |
| `ShortURL.clickCount` | `AtomicInteger` | Lock-free analytics increment |
| `codeToUrl`, `longToCode` | `ConcurrentHashMap` | Thread-safe storage and lookup |
| `RandomBase62Generator` | `ThreadLocalRandom` | No shared RNG contention |
```
Known limits:
  shorten() is check-then-act (containsKey, then put) and is not atomic.
  With the counter generator codes never repeat, so this is safe.
  With random/hash generators two threads could pick the same code and the later put wins.
  A production version would use putIfAbsent on codeToUrl.
  The same applies to dedup (two threads shortening the same URL can create two codes)
  and to shortenWithAlias (containsKey then put).
```
### Project Structure
```
URLShortener/
|-- entities/
|   |-- URLShortenerService.java  (shorten, alias, resolve, delete, stats)
|   +-- ShortURL.java             (code, longUrl, TTL, AtomicInteger clicks)
|-- generator/
|   |-- CodeGenerator.java            (interface)
|   |-- CounterBase62Generator.java   (AtomicLong -> base62)
|   |-- RandomBase62Generator.java    (random 6-char)
|   +-- HashBasedGenerator.java       (MD5 -> base62)
|-- Main.java
+-- URLShortenerDesign.md
```