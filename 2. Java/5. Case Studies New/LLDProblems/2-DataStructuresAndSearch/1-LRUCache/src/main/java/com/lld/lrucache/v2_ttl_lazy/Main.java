package com.lld.lrucache.v2_ttl_lazy;

// V2: Cache + Eviction + TTL (lazy eviction at get only)
public class Main {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("========== V2: Cache + TTL (Lazy Get Eviction) ==========\n");

        testLazyTTLExpiry();
        testDeadWeightProblem();
    }

    static void testLazyTTLExpiry() throws InterruptedException {
        System.out.println("--- Lazy TTL Expiry ---");
        Cache cache = new Cache(3, new LRUEviction());

        cache.put(1, "A", 200);   // expires in 200ms
        cache.put(2, "B", 500);   // expires in 500ms
        cache.put(3, "C");        // no TTL

        System.out.println("get(1) = " + cache.get(1));  // A -- still alive
        Thread.sleep(300);
        System.out.println("get(1) = " + cache.get(1));  // null -- expired (lazy purge)
        System.out.println("get(2) = " + cache.get(2));  // B -- still alive
        System.out.println("get(3) = " + cache.get(3));  // C -- no TTL
        System.out.println("size   = " + cache.size());   // 2 (key=1 was removed)
        System.out.println();
    }

    static void testDeadWeightProblem() throws InterruptedException {
        System.out.println("--- Dead Weight Problem (V2 limitation) ---");
        // Capacity=3, LRU eviction
        // Put 3 entries with short TTL, they expire but nobody calls get() on them
        // When we put a 4th entry, LRU evicts a valid entry even though expired ones exist
        Cache cache = new Cache(3, new LRUEviction());

        cache.put(1, "A", 100);   // will expire
        cache.put(2, "B", 100);   // will expire
        cache.put(3, "C");        // no TTL -- always valid
        cache.get(3);             // touch key=3 > front

        Thread.sleep(200);  // keys 1,2 have expired but no one accesses them

        // Cache is "full" (size=3) even though 2 entries are dead weight
        // LRU will evict the tail, which could be key=1 (expired) or key=2 (expired)
        // It works out here because expired entries are at the tail (LRU order)
        // But with different access patterns, valid entries could be evicted unfairly.
        // V3 fixes this by purging expired entries BEFORE strategy eviction.
        cache.put(4, "D");
        System.out.println("After put(4): size=" + cache.size());
        System.out.println("get(3) = " + cache.get(3));  // C -- should survive
        System.out.println("get(4) = " + cache.get(4));  // D -- just added
        System.out.println();
    }
}
