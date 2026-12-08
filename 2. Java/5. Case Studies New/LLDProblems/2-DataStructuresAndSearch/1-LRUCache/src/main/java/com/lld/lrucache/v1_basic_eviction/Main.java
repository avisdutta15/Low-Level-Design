package com.lld.lrucache.v1_basic_eviction;

// V1: Basic Cache + Eviction Strategies (LRU, LFU, FIFO) -- No TTL
public class Main {

    public static void main(String[] args) {
        System.out.println("========== V1: Cache with Pluggable Eviction ==========\n");

        testLRU();
        testLFU();
        testFIFO();
        testLFUProduction();
    }

    static void testLRU() {
        System.out.println("--- LRU Eviction ---");
        Cache cache = new Cache(3, new LRUEviction());

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");
        System.out.println("get(1) = " + cache.get(1));  // touches 1, moves to front
        // Order: 1(front) > 3 > 2(tail/LRU)
        cache.put(4, "D");  // should evict key=2 (LRU tail)
        System.out.println("get(2) = " + cache.get(2));  // null -- evicted
        System.out.println("size   = " + cache.size());   // 3
        System.out.println();
    }

    static void testLFU() {
        System.out.println("--- LFU Eviction ---");
        Cache cache = new Cache(3, new LFUEviction());

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");
        cache.get(1);  // accessCount: 1>1
        cache.get(1);  // accessCount: 1>2
        cache.get(2);  // accessCount: 2>1
        // accessCount: 1=2, 2=1, 3=0 > key=3 has lowest
        cache.put(4, "D");  // should evict key=3 (lowest accessCount)
        System.out.println("get(3) = " + cache.get(3));  // null -- evicted
        System.out.println("get(1) = " + cache.get(1));  // A -- still here
        System.out.println("size   = " + cache.size());   // 3
        System.out.println();
    }

    static void testFIFO() {
        System.out.println("--- FIFO Eviction ---");
        Cache cache = new Cache(3, new FIFOEviction());

        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");
        cache.get(1);  // access doesn't matter for FIFO
        cache.get(1);
        // key=1 was created first > FIFO evicts it
        cache.put(4, "D");  // should evict key=1 (oldest createdAtMs)
        System.out.println("get(1) = " + cache.get(1));  // null -- evicted
        System.out.println("get(2) = " + cache.get(2));  // B -- still here
        System.out.println("size   = " + cache.size());   // 3
        System.out.println();
    }

    static void testLFUProduction() {
        System.out.println("--- LFU Production (O(1) Frequency Buckets) ---");
        Cache cache = new Cache(3, new LFUEvictionProduction());

        // Basic: evict least frequently used
        cache.put(1, "A");
        cache.put(2, "B");
        cache.put(3, "C");
        cache.get(1);  // freq: 1>2
        cache.get(1);  // freq: 1>3
        cache.get(2);  // freq: 2>2
        // freq: 1=3, 2=2, 3=1 > key=3 has lowest freq
        cache.put(4, "D");  // should evict key=3
        System.out.println("get(3) = " + cache.get(3));  // null -- evicted
        System.out.println("get(1) = " + cache.get(1));  // A -- most frequent

        // LRU tiebreak: same freq > evict oldest insertion
        Cache tieCache = new Cache(3, new LFUEvictionProduction());
        tieCache.put(10, "X");
        tieCache.put(20, "Y");
        tieCache.put(30, "Z");
        // All at freq=1 (no gets). 10 inserted first > evict 10
        tieCache.put(40, "W");
        System.out.println("get(10) = " + tieCache.get(10)); // null -- evicted (oldest at freq 1)
        System.out.println("get(20) = " + tieCache.get(20)); // Y -- survived (newer at freq 1)

        // After access, freq changes don't break
        Cache accessCache = new Cache(2, new LFUEvictionProduction());
        accessCache.put(1, "A");
        accessCache.put(2, "B");
        accessCache.get(2); accessCache.get(2); accessCache.get(2); // freq: 2>4
        accessCache.get(1); // freq: 1>2
        // freq: 1=2, 2=4 > evict key=1
        accessCache.put(3, "C");
        System.out.println("get(1) = " + accessCache.get(1)); // null -- evicted (lower freq)
        System.out.println("get(2) = " + accessCache.get(2)); // B -- highest freq, survived

        System.out.println("size   = " + accessCache.size()); // 2
        System.out.println();
    }
}

