package com.lld.lrucache.v4_thread_safe;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

// V4: Cache + Eviction + TTL + PQ + Background Thread + Locking
// Tests concurrent access with 10 threads, verifies 0 errors
public class Main {

    public static void main(String[] args) throws Exception {
        System.out.println("========== V4: Thread-Safe Cache ==========\n");

        testConcurrentAccess();
        testBackgroundSweep();
    }

    static void testConcurrentAccess() throws Exception {
        System.out.println("--- Concurrent Access (10 threads) ---");

        try (Cache cache = new Cache(100, new LRUEviction(), 500)) {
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
                            // Value may be null if evicted by another thread, that's fine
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

    static void testBackgroundSweep() throws Exception {
        System.out.println("--- Background Sweep ---");

        try (Cache cache = new Cache(10, new LRUEviction(), 100)) {
            // Add entries with short TTL
            cache.put(1, "A", 150);
            cache.put(2, "B", 150);
            cache.put(3, "C");  // no TTL

            System.out.println("Before sweep: size=" + cache.size());

            // Wait for background sweeper to run (sweepInterval=100ms, TTL=150ms)
            Thread.sleep(400);

            System.out.println("After sweep:  size=" + cache.size());  // should be 1 (key=3)
            System.out.println("get(1) = " + cache.get(1));  // null -- purged by sweep
            System.out.println("get(3) = " + cache.get(3));  // C -- no TTL
            System.out.println();
        }
    }
}
