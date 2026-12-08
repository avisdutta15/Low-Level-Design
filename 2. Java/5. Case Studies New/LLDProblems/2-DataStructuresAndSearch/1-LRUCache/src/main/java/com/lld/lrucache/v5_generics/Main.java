package com.lld.lrucache.v5_generics;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

// V5: Generic Cache<K, V> -- tests with Cache<String, Integer> and Cache<Integer, String>
public class Main {

    public static void main(String[] args) throws Exception {
        System.out.println("========== V5: Generic Cache<K, V> ==========\n");

        testStringIntCache();
        testIntStringCache();
        testConcurrentGeneric();
    }

    static void testStringIntCache() throws Exception {
        System.out.println("--- Cache<String, Integer> with LRU ---");
        try (Cache<String, Integer> cache = new Cache<>(3, new LRUEviction<>(), 500)) {
            cache.put("alpha", 1);
            cache.put("beta", 2);
            cache.put("gamma", 3);

            System.out.println("get(alpha) = " + cache.get("alpha"));  // 1 -- moves to front
            // Order: alpha(front) > gamma > beta(tail/LRU)
            cache.put("delta", 4);  // evicts "beta" (LRU)
            System.out.println("get(beta)  = " + cache.get("beta"));   // null -- evicted
            System.out.println("get(delta) = " + cache.get("delta"));  // 4
            System.out.println("size       = " + cache.size());         // 3
            System.out.println();
        }
    }

    static void testIntStringCache() throws Exception {
        System.out.println("--- Cache<Integer, String> with LFU + TTL ---");
        try (Cache<Integer, String> cache = new Cache<>(3, new LFUEviction<>(), 500)) {
            cache.put(1, "A", 200);   // TTL 200ms
            cache.put(2, "B");        // no TTL
            cache.put(3, "C");        // no TTL

            cache.get(2);  // accessCount: 2>1
            cache.get(2);  // accessCount: 2>2
            cache.get(3);  // accessCount: 3>1

            Thread.sleep(300);  // key=1 expires

            // key=1 expired, should be purged; key=2 has most accesses
            cache.put(4, "D");
            System.out.println("get(1) = " + cache.get(1));  // null -- expired
            System.out.println("get(2) = " + cache.get(2));  // B -- most accessed
            System.out.println("get(4) = " + cache.get(4));  // D -- just added
            System.out.println("size   = " + cache.size());   // 3
            System.out.println();
        }
    }

    static void testConcurrentGeneric() throws Exception {
        System.out.println("--- Concurrent Generic Cache (10 threads) ---");

        try (Cache<Integer, String> cache = new Cache<>(100, new LRUEviction<>(), 500)) {
            int threadCount = 10;
            int opsPerThread = 1000;
            CountDownLatch latch = new CountDownLatch(threadCount);
            AtomicInteger errors = new AtomicInteger(0);

            for (int t = 0; t < threadCount; t++) {
                final int threadId = t;
                new Thread(() -> {
                    try {
                        for (int i = 0; i < opsPerThread; i++) {
                            int key = threadId * opsPerThread + i;
                            cache.put(key, "val-" + key);
                            String val = cache.get(key);
                            if (val != null && !val.equals("val-" + key)) {
                                errors.incrementAndGet();
                            }
                        }
                    } catch (Exception e) {
                        errors.incrementAndGet();
                        e.printStackTrace();
                    } finally {
                        latch.countDown();
                    }
                }).start();
            }

            latch.await();
            System.out.println("Errors:     " + errors.get());
            System.out.println("Cache size: " + cache.size());
            System.out.println("Result:     " + (errors.get() == 0 ? "PASS" : "FAIL"));
            System.out.println();
        }
    }
}
