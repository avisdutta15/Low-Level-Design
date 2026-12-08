package com.lld.lrucache.v3_ttl_pq_purge;

// V3: Cache + Eviction + TTL (lazy get + PQ purge on put)
// Demonstrates dead weight fix -- expired MRU entries purged before valid LRU entry evicted
public class Main {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("========== V3: Cache + TTL + PQ Purge ==========\n");

        testDeadWeightFix();
        testGhostEntryPattern();
    }

    static void testDeadWeightFix() throws InterruptedException {
        System.out.println("--- Dead Weight Fix (PQ purge before eviction) ---");
        // Scenario: expired MRU entries should be purged, saving valid LRU entry
        Cache cache = new Cache(3, new LRUEviction());

        cache.put(1, "A");             // no TTL -- always valid
        cache.put(2, "B", 100);   // expires in 100ms -- MRU position
        cache.put(3, "C", 100);   // expires in 100ms -- MRU position

        // Access key=1 to make it MRU, but keys 2,3 have short TTL
        cache.get(1);
        // DLL order: 1(front) > 3 > 2(tail)
        // In V2, expired keys 2,3 would be dead weight and LRU would evict key=2 (tail)
        // But key=2 is already expired! The strategy would work "accidentally" here.

        // Better scenario: all 3 entries, 2 with TTL, then add 4th
        Thread.sleep(200);  // keys 2,3 expire

        // PQ purge should remove expired keys 2,3 BEFORE strategy eviction
        cache.put(4, "D");
        System.out.println("get(1) = " + cache.get(1));  // A -- not evicted! PQ saved it
        System.out.println("get(4) = " + cache.get(4));  // D -- just added
        System.out.println("get(2) = " + cache.get(2));  // null -- expired, purged
        System.out.println("get(3) = " + cache.get(3));  // null -- expired, purged
        System.out.println("size   = " + cache.size());   // 2
        System.out.println();
    }

    static void testGhostEntryPattern() throws InterruptedException {
        System.out.println("--- Ghost Entry Pattern (TTL update) ---");
        Cache cache = new Cache(3, new LRUEviction());

        cache.put(1, "A", 200);   // TTL 200ms
        cache.put(2, "B");
        cache.put(3, "C");

        // Update key=1 with new TTL -- old PQ entry becomes stale
        cache.put(1, "A-updated", 5000);  // new TTL 5s

        Thread.sleep(300);  // original 200ms TTL would have expired

        // key=1 should still be alive because TTL was updated
        System.out.println("get(1) = " + cache.get(1));  // A-updated -- alive (new TTL)
        System.out.println("size   = " + cache.size());   // 3
        System.out.println();
    }
}
