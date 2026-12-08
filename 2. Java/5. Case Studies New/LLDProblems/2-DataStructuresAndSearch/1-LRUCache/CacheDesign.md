# In-Memory Cache — LLD (5 Progressive Versions)

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Version Progression](#3-version-progression)
- [4. V1 — Basic Cache + Eviction Strategies](#4-v1--basic-cache--eviction-strategies)
- [5. V2 — + TTL (Lazy at Get)](#5-v2---ttl-lazy-at-get)
- [6. V3 — + PriorityQueue Purge (Dead Weight Fix)](#6-v3---priorityqueue-purge-dead-weight-fix)
- [7. V4 — + ReentrantLock + Background Sweep](#7-v4---reentrantlock--background-sweep)
- [8. V5 — + Generics](#8-v5---generics)
- [9. Eviction Strategies Deep Dive](#9-eviction-strategies-deep-dive)
- [10. PlantUML Class Diagram (V5)](#10-plantuml-class-diagram-v5)
- [11. Complexity Summary](#11-complexity-summary)
- [12. Interview Flow](#12-interview-flow)

---

## 1. Problem Statement

Design an in-memory key-value cache with a fixed capacity, pluggable eviction strategies (LRU, LFU, FIFO), per-entry TTL with expiry handling, and thread safety — built progressively across 5 versions.

---

## 2. Domain Notes

```
A Cache stores key-value pairs up to a fixed capacity.
When full, an EvictionStrategy decides which key to remove.
Each entry is a Node in a DoublyLinkedList (DLL) + a HashMap for O(1) lookup.
  DLL with sentinel head/tail — head = MRU, tail = LRU.
  get() promotes to head (MRU). Eviction removes from tail (LRU).

Eviction strategies are pluggable:
  LRU  — evict tail of DLL (O(1))
  LFU  — evict lowest access count (O(N) scan, or O(1) with frequency buckets)
  FIFO — evict oldest created (O(N) scan)
  LFUProduction — O(1) using frequency buckets + LinkedHashSet for LRU tiebreak

TTL (time-to-live):
  Each entry has an optional expiresAtMs (Long.MAX_VALUE = no TTL).
  Lazy eviction: check on get() — if expired, remove and return null.
  PQ purge: on put() when full, purge expired via PriorityQueue before strategy eviction.
  Background sweep: ScheduledExecutorService periodically purges expired entries.

Dead Weight Problem (V2):
  Expired entries that are never accessed hold capacity hostage.
  A valid LRU entry gets evicted while expired entries still occupy slots.
  Fixed in V3 by purging expired entries from PQ before falling back to strategy eviction.

Ghost Entry Pattern (V3+):
  When TTL is updated, old PQ entry becomes stale (can't remove from heap).
  On purge: if node.expiresAtMs != pqEntry.expiresAtMs → stale → discard.

Thread Safety (V4+):
  ReentrantLock (NOT ReadWriteLock) — because get() always writes (touch + moveToFront).
  Every operation is exclusive. ReadWriteLock would add complexity with zero benefit.

Lifecycle Hooks on EvictionStrategy:
  onInsert(key), onAccess(key), onRemove(key) — default no-op.
  LFU/FIFO/LRU don't need them. LFUProduction uses them to maintain frequency buckets.
```

---

## 3. Version Progression

| Version | What's Added | Key Concept |
|---------|-------------|-------------|
| **V1** | DLL + HashMap + Pluggable Eviction (LRU/LFU/FIFO) | Core cache, O(1) LRU via DLL tail |
| **V2** | + TTL with lazy eviction at get() | Dead weight problem exposed |
| **V3** | + PriorityQueue purge on put() | Dead weight fix, ghost entry pattern |
| **V4** | + ReentrantLock + background sweep | Thread safety, why not ReadWriteLock |
| **V5** | + Generics `Cache<K, V>` | Production-ready generic API |

Each version builds on the previous. All versions include `LFUEvictionProduction` (O(1) frequency buckets).

```
V1: Cache(capacity, strategy)
      ↓ add TTL
V2: Cache(capacity, strategy) + put(key, value, ttlMs) + lazy expiry on get
      ↓ add PQ for dead weight fix
V3: Cache(capacity, strategy) + PQ purge on put + ghost entries
      ↓ add threading
V4: Cache(capacity, strategy, sweepMs) + ReentrantLock + background sweep
      ↓ add generics
V5: Cache<K, V>(capacity, strategy, sweepMs) — fully generic
```

---

## 4. V1 — Basic Cache + Eviction Strategies

No TTL. `int` keys, `String` values.

### Core Data Structures
```
HashMap<Integer, Node>  — O(1) key lookup
DoublyLinkedList         — tracks access order (head=MRU, tail=LRU)
  Sentinel head/tail     — addFirst/remove/removeLast never need null checks
```

### Operations
```
get(key):
  node = map.get(key)
  if null → return null
  node.touch()             // update lastAccessedMs, accessCount++
  list.moveToFront(node)   // promote to MRU
  strategy.onAccess(key)
  return node.value

put(key, value):
  if key exists → update value, touch, moveToFront, onAccess
  if full → victimKey = strategy.selectEviction(list, map)
            remove victim from map + list, onRemove
  add new node to map + list.addFirst, onInsert
```

### Node Metadata
```java
int key, String value
Node prev, next                     // DLL pointers
long createdAtMs, lastAccessedMs    // for FIFO, LFU tiebreak
int accessCount                     // for LFU
touch() → lastAccessedMs = now, accessCount++
```

---

## 5. V2 — + TTL (Lazy at Get)

Same as V1 but Node adds `long expiresAtMs` + `boolean hasExpired()`.

### What Changes
```
put(key, value, ttlMs):
  expiresAt = now + ttlMs  (0 → Long.MAX_VALUE = no TTL)

get(key):
  if node.hasExpired() → remove from map + list, onRemove → return null
  (this is lazy eviction — expired entries discovered only on access)
```

### The Dead Weight Problem
```
Cache capacity = 3
put(1, "A", ttl=500ms)   // expires soon
put(2, "B", ttl=500ms)   // expires soon
put(3, "C", ttl=60s)     // long TTL
get(1); get(2);           // 1,2 are MRU (at front)

... 600ms later — 1 and 2 are expired but still in cache ...

put(4, "D") → cache full → strategy evicts LRU → EVICTS KEY 3 (valid!)
             while keys 1 and 2 (expired) still hold capacity!
```

V3 fixes this.

---

## 6. V3 — + PriorityQueue Purge (Dead Weight Fix)

Adds `PriorityQueue<ExpiryEntry>` sorted by expiresAtMs (soonest first).

### What Changes
```
put(key, value, ttlMs):
  if ttlMs > 0 → expiryPQ.offer(new ExpiryEntry(key, expiresAt))
  if full → purgeExpired() first, then strategy eviction if still full

put(key, value, newTtl) on existing key:
  Update node.expiresAtMs, offer new PQ entry
  Old PQ entry becomes stale → ghost entry pattern
```

### purgeExpired() — 4 States
```
while PQ not empty:
  peek top entry:
    Ghost:   key not in map (already evicted/removed) → poll, continue
    Stale:   node.expiresAtMs != entry.expiresAtMs (TTL updated) → poll, continue
    Expired: expiresAtMs < now → poll, remove from map+list
    Alive:   soonest-to-expire is still valid → break (nothing more to purge)
```

### Dead Weight Fixed
```
put(4, "D") → full → purgeExpired():
  PQ peek → key=1, expired → remove key 1 ✓
  PQ peek → key=2, expired → remove key 2 ✓
  Now size < capacity → insert key 4 without evicting key 3 ✓
```

---

## 7. V4 — + ReentrantLock + Background Sweep

Same as V3 but thread-safe.

### Why ReentrantLock (NOT ReadWriteLock)?
```
ReadWriteLock benefit: multiple concurrent readers, exclusive writers.
But in an LRU cache, get() is ALWAYS a write:
  - touch() updates lastAccessedMs and accessCount
  - moveToFront() mutates the DLL

Every operation mutates state → no read-only operations → ReadWriteLock = zero benefit.
ReentrantLock is simpler and honest.
```

### Thread Safety
```java
public String get(int key) {
    lock.lock();
    try { ... } finally { lock.unlock(); }
}
```

### Background Sweep
```java
ScheduledExecutorService sweeper;
sweeper.scheduleAtFixedRate(this::sweep, intervalMs, intervalMs, MILLISECONDS);

private void sweep() {
    lock.lock();
    try { purgeExpired(); }
    finally { lock.unlock(); }
}
```

Implements `AutoCloseable` → `close()` calls `sweeper.shutdownNow()`.

---

## 8. V5 — + Generics

Same as V4 but `Cache<K, V>`, `Node<K, V>`, `EvictionStrategy<K, V>`.

```java
Cache<String, Integer> cache = new Cache<>(100, new LRUEviction<>(), 5000);
cache.put("user:123", 42, 60000); // TTL 60s
Integer val = cache.get("user:123");
```

All strategies are generic: `LRUEviction<K, V>`, `LFUEvictionProduction<K, V>`, etc.

---

## 9. Eviction Strategies Deep Dive

### LRU — O(1) via DLL tail
```
selectEviction: return list.peekLast().key (tail = least recently used)
No internal state needed — DLL order is the truth.
```

### LFU (scan) — O(N)
```
selectEviction: scan all entries, find min accessCount (tie: oldest lastAccessedMs)
Simple but slow for large caches.
```

### FIFO — O(N)
```
selectEviction: scan all entries, find min createdAtMs
Access doesn't change eviction order — insertion time is fixed.
```

### LFUProduction — O(1) via Frequency Buckets

```
Data structures:
  keyFreq:    Map<key, currentFreq>         — which freq bucket this key is in
  freqBucket: Map<freq, LinkedHashSet<key>> — all keys at this frequency
              LinkedHashSet = insertion-ordered → LRU tiebreak among same-freq
  minFreq:    int — lowest non-empty freq (eviction target)

onInsert(key):
  keyFreq[key] = 1
  bucket[1].add(key)
  minFreq = 1                    // new key is always the new minimum

onAccess(key):
  f = keyFreq[key]
  bucket[f].remove(key)          // leave old bucket
  if bucket[f] empty && f == minFreq → minFreq = f + 1
  keyFreq[key] = f + 1
  bucket[f+1].add(key)           // enter new bucket

selectEviction:
  victim = bucket[minFreq].iterator().next()  // first = oldest = LRU tiebreak
  bucket[minFreq].remove(victim)
  keyFreq.remove(victim)
  return victim

onRemove(key):
  f = keyFreq.remove(key)
  bucket[f].remove(key)
```

All O(1). LinkedHashSet gives LRU ordering among keys with the same frequency.

### Lifecycle Hooks (Strategy Interface)
```java
interface EvictionStrategy {
    int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map);

    default void onAccess(int key) {}   // called on get + put-update
    default void onInsert(int key) {}   // called on new key insert
    default void onRemove(int key) {}   // called on eviction + manual remove
}
```

LRU/LFU-scan/FIFO use default no-ops. LFUProduction uses all three hooks.

---

## 10. PlantUML Class Diagram (V5)

```plantuml
@startuml
skinparam classAttributeIconSize 0

class "Cache<K,V>" as Cache {
    - capacity : int
    - map : HashMap<K, Node<K,V>>
    - list : DoublyLinkedList<K,V>
    - strategy : EvictionStrategy<K,V>
    - expiryPQ : PriorityQueue<ExpiryEntry<K>>
    - lock : ReentrantLock
    - sweeper : ScheduledExecutorService
    + get(K) : V
    + put(K, V, ttlMs)
    + put(K, V)
    + remove(K) : V
    + size() : int
    + close()
}

class "Node<K,V>" as Node {
    - key : K
    - value : V
    - prev, next : Node
    - expiresAtMs : long
    - createdAtMs : long
    - lastAccessedMs : long
    - accessCount : int
    + touch()
    + hasExpired() : boolean
}

class "DoublyLinkedList<K,V>" as DLL {
    - head : Node (sentinel)
    - tail : Node (sentinel)
    + addFirst(Node)
    + remove(Node)
    + removeLast() : Node
    + peekLast() : Node
    + moveToFront(Node)
}

class "ExpiryEntry<K>" as EE {
    - key : K
    - expiresAtMs : long
}

interface "EvictionStrategy<K,V>" as ES {
    + selectEviction(DLL, Map) : K
    + onAccess(K)
    + onInsert(K)
    + onRemove(K)
}

class "LRUEviction<K,V>" as LRU implements ES {
    O(1) — peekLast().key
}

class "LFUEviction<K,V>" as LFU implements ES {
    O(N) — scan min accessCount
}

class "FIFOEviction<K,V>" as FIFO implements ES {
    O(N) — scan min createdAtMs
}

class "LFUEvictionProduction<K,V>" as LFUP implements ES {
    - keyFreq : Map<K, Integer>
    - freqBucket : Map<Integer, LinkedHashSet<K>>
    - minFreq : int
    O(1) — frequency buckets
}

Cache --> Node : stores
Cache --> DLL : maintains order
Cache --> ES : delegates eviction
Cache --> EE : PQ entries
DLL --> Node : head/tail sentinels

@enduml
```

---

## 11. Complexity Summary

| Operation | V1 (no TTL) | V2 (+lazy TTL) | V3 (+PQ) | V4 (+lock) | V5 (generic) |
|---|---|---|---|---|---|
| get | O(1) | O(1) | O(1) | O(1) locked | O(1) locked |
| put (LRU) | O(1) | O(1) | O(log N) PQ | O(log N) locked | O(log N) locked |
| put (LFUProd) | O(1) | O(1) | O(log N) PQ | O(log N) locked | O(log N) locked |
| evict (LRU) | O(1) | O(1) | O(1) | O(1) | O(1) |
| evict (LFUProd) | O(1) | O(1) | O(1) | O(1) | O(1) |
| evict (LFU scan) | O(N) | O(N) | O(N) | O(N) | O(N) |
| TTL check | N/A | O(1) lazy | O(1) lazy + PQ | O(1) + sweep | O(1) + sweep |
| Dead weight | N/A | YES (problem) | NO (fixed by PQ) | NO | NO |
| Thread safe | No | No | No | Yes (ReentrantLock) | Yes |
| Generics | No | No | No | No | Yes |

---

## 12. Interview Flow

```
1. "In-memory cache with fixed capacity and pluggable eviction"
2. Core: DLL (sentinel head/tail) + HashMap — O(1) get, O(1) LRU evict
3. Eviction strategies: LRU (DLL tail O(1)), LFU (scan O(N) or buckets O(1)), FIFO (scan O(N))
4. LFUProduction: frequency buckets + LinkedHashSet for LRU tiebreak — all O(1)
   — onInsert → bucket[1], onAccess → move bucket[f]→bucket[f+1], evict → first from bucket[minFreq]
5. TTL: per-entry expiresAtMs, lazy check on get (V2)
6. Dead weight problem: expired entries hold capacity → valid entries evicted
7. Fix: PriorityQueue purge on put — purge expired before strategy eviction (V3)
8. Ghost entries: TTL update → old PQ entry stale → discard on purge
9. Thread safety: ReentrantLock, NOT ReadWriteLock (get is always a write)
10. Background sweep: ScheduledExecutorService purges expired under lock (V4)
11. Generics: Cache<K, V> (V5)
```

### Project Structure
```
_16_Cache/
├── v1/  Basic + Eviction (LRU, LFU, FIFO, LFUProduction), no TTL
├── v2/  + TTL lazy at get (dead weight problem)
├── v3/  + PQ purge on put (dead weight fix, ghost entries)
├── v4/  + ReentrantLock + background sweep
├── v5/  + Generics Cache<K, V>
└── Cache_Design.md
```
