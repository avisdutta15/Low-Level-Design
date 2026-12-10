# Bloom Filter -- LLD

## Table of Contents
- [1. Problem Statement](#1-problem-statement)
- [2. Domain Notes](#2-domain-notes)
- [3. Requirements](#3-requirements)
- [4. Core Entities](#4-core-entities)
- [5. Entity Details](#5-entity-details)
- [6. How It Works](#6-how-it-works)
- [7. Optimal Parameters](#7-optimal-parameters)
- [8. Concurrency](#8-concurrency)

---

## 1. Problem Statement

Design a Bloom filter -- a space-efficient probabilistic data structure that tests whether an element is a member of a set. False positives are possible (says "maybe yes" when it's actually no), but false negatives are not (if it says "no", the element is definitely not in the set).

---

## 2. Domain Notes

```
A Bloom filter is a bit array of size M with K independent hash functions.

Add(element):
  For each of K hash functions, compute hash(element) % M -> set that bit to 1.
  One element sets K bits.

MightContain(element):
  For each of K hash functions, compute hash(element) % M -> check that bit.
  If ALL K bits are 1 -> "probably yes" (might be a false positive).
  If ANY bit is 0 -> "definitely no" (guaranteed, no false negatives).

Why false positives?
  Different elements can hash to the same bit positions.
  As more elements are added, more bits become 1.
  Eventually, all K bits for a never-added element might be 1 by coincidence.

Why no false negatives?
  If element was added, its K bits were set to 1.
  Bits are never cleared (no remove operation).
  So those K bits will always be 1.

Trade-offs:
  Space: O(M) bits -- vastly more efficient than storing actual elements.
  Time: O(K) per add/query -- K hash computations.
  False positive rate: depends on M (bit array size), K (hash count), N (elements added).
  No delete: standard Bloom filter doesn't support removal (Counting Bloom Filter does).

Use cases:
  - Spell checkers (is this word in the dictionary?)
  - Web crawlers (have we visited this URL?)
  - Database query optimization (is this key definitely NOT in the DB?)
  - Caching (avoid expensive lookups for missing keys)
  - Malware detection (is this file hash in the known-bad list?)

Hash functions:
  Instead of K truly independent hash functions, we use the double-hashing technique:
    hash_i(element) = (hash1(element) + i * hash2(element)) % M
  where hash1 = element.hashCode(), hash2 = FNV-1a or similar.
  This gives K different positions from just 2 hash computations.
```

---

## 3. Requirements

### Functional
1. Add an element to the filter
2. Query whether an element might be in the filter
3. Configurable expected insertions and desired false positive rate
4. Automatically compute optimal bit array size (M) and hash count (K)
5. Report current false positive probability and fill ratio

### Non-Functional
1. Space-efficient -- bit array, not element storage
2. O(K) per operation -- fast
3. Thread-safe for concurrent add and query
4. No false negatives guaranteed

---

## 4. Core Entities

```
BloomFilter<T>
  |-- BitSet bitArray       (M bits)
  |-- int numHashFunctions  (K)
  |-- int bitArraySize      (M)
  |-- int insertedCount     (N -- for stats)
  |-- HashStrategy          (pluggable hash function)
  |-- Object lock           (for thread-safe add)
  |
  +-- BloomFilterBuilder<T> (fluent: expectedInsertions + falsePositiveRate -> optimal M, K)
```

---

## 5. Entity Details

### BloomFilter

| Field/Method | Description |
|---|---|
| `BitSet bitArray` | Bit array of size M |
| `int bitArraySize (M)` | Total bits |
| `int numHashFunctions (K)` | Number of hash functions |
| `int insertedCount` | Elements added so far |
| `add(element)` | Compute K hashes, set K bits to 1 |
| `mightContain(element) -> boolean` | Compute K hashes, check all K bits. All 1 -> true (maybe). Any 0 -> false (definitely not). |
| `getExpectedFalsePositiveRate() -> double` | (1 - e^(-KN/M))^K |
| `getFillRatio() -> double` | Fraction of bits set to 1 |

### BloomFilterBuilder

| Method | Description |
|---|---|
| `expectedInsertions(n)` | How many elements will be added |
| `falsePositiveRate(p)` | Desired max false positive probability |
| `build() -> BloomFilter` | Computes optimal M and K, creates filter |

---

## 6. How It Works

### Add("hello")

```
hash1("hello") = 12345
hash2("hello") = 67890
K = 3, M = 1000

position_0 = (12345 + 0 * 67890) % 1000 = 345
position_1 = (12345 + 1 * 67890) % 1000 = 235
position_2 = (12345 + 2 * 67890) % 1000 = 125

Set bits 345, 235, 125 to 1.
```

### MightContain("hello") -> true

```
Same positions: 345, 235, 125 -- all are 1 -> "probably yes"
```

### MightContain("world") -> false

```
hash1("world") = 54321, hash2("world") = 11111
position_0 = 321, position_1 = 432, position_2 = 543

If bit 432 is 0 -> "definitely not in the set"
(Even if 321 and 543 happen to be 1 from other elements)
```

### False Positive Example

```
After adding many elements, most bits are 1.
mightContain("never-added") checks 3 positions.
All 3 happen to be 1 (set by OTHER elements).
Returns true -- FALSE POSITIVE.
The element was never added, but the filter can't tell.
```

---

## 7. Optimal Parameters

```
Given:
  N = expected number of insertions
  P = desired false positive rate

Optimal bit array size:
  M = -(N * ln(P)) / (ln(2)^2)

Optimal number of hash functions:
  K = (M / N) * ln(2)

Example:
  N = 1,000,000 elements, P = 1% (0.01)
  M = 9,585,059 bits (~1.14 MB)
  K = 7 hash functions

  For comparison, storing 1M strings would take ~50MB+.
  Bloom filter uses ~1MB for 1% false positive rate.
```

---

## 8. Concurrency

| Component | Mechanism | Why |
|---|---|---|
| `add()` | `synchronized` | Setting multiple bits must be atomic (no partial add visible) |
| `mightContain()` | No lock needed | BitSet reads are safe if we accept eventual consistency |
| `insertedCount` | Incremented inside synchronized add | Consistent with bit mutations |

```
Why synchronized on add but not on mightContain?
  add() sets K bits -- must be atomic (can't have another thread see only 2 of 3 bits set).
  mightContain() reads K bits -- if a concurrent add is in progress, we might
  get a stale "not found" (safe -- no false negative from the ADDED set).
  
  For strict consistency: synchronize mightContain too.
  For throughput: leave mightContain lock-free (acceptable for probabilistic structure).
```

### Project Structure
```
bloomfilter/
|-- BloomFilter.java          (bit array + K hashes + add/mightContain)
|-- BloomFilterBuilder.java   (optimal M, K from N, P)
|-- HashStrategy.java         (interface for hash computation)
|-- DoubleHashStrategy.java   (hash1 + i*hash2 technique)
|-- Main.java                 (demo: add elements, query, false positive test)
+-- BloomFilterDesign.md
```
