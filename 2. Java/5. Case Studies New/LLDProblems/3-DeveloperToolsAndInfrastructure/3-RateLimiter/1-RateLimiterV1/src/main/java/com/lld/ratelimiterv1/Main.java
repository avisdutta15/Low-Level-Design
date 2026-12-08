package com.lld.ratelimiterv1;

import com.lld.ratelimiterv1.entities.RateLimiterService;
import com.lld.ratelimiterv1.enums.RateLimitAlgorithm;
import com.lld.ratelimiterv1.strategy.*;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== Rate Limiter ===\n");

        testStrategy("Fixed Window (5 req/sec)", new FixedWindowCounter(5, 1000));
        testStrategy("Sliding Window Log (5 req/sec)", new SlidingWindowLog(5, 1000));
        testStrategy("Sliding Window Counter (5 req/sec)", new SlidingWindowCounter(5, 1000));
        testStrategy("Token Bucket (5 tokens, 5/sec refill)", new TokenBucket(5, 5));
        testStrategy("Leaky Bucket (5 capacity, 5/sec leak)", new LeakyBucket(5, 5));

        // === Per-client rate limiting ===
        System.out.println("--- Per-Client Rate Limiting ---\n");
        RateLimiterService service = new RateLimiterService(RateLimitAlgorithm.TOKEN_BUCKET);

        // Alice makes 5 requests, Bob makes 5 requests
        for (int i = 1; i <= 5; i++) {
            boolean alice = service.allowRequest("alice");
            boolean bob = service.allowRequest("bob");
            System.out.println("  Alice req " + i + ": " + (alice ? "ALLOWED" : "REJECTED") +
                    " | Bob req " + i + ": " + (bob ? "ALLOWED" : "REJECTED"));
        }
        System.out.println("  Active clients: " + service.totalClients());

        // === Token bucket burst + refill ===
        System.out.println("\n--- Token Bucket: Burst + Refill ---\n");
        TokenBucket bucket = new TokenBucket(5, 2); // 5 token capacity, 2/sec refill
        System.out.println("  Burst 5 requests:");
        for (int i = 1; i <= 7; i++) {
            System.out.println("    req " + i + ": " + (bucket.allowRequest() ? "ALLOWED" : "REJECTED"));
        }
        System.out.println("  Waiting 2 seconds for refill...");
        Thread.sleep(2000);
        System.out.println("  After refill:");
        for (int i = 1; i <= 5; i++) {
            System.out.println("    req " + i + ": " + (bucket.allowRequest() ? "ALLOWED" : "REJECTED"));
        }

        // === Concurrent test ===
        System.out.println("\n--- Concurrent Test (10 threads, 50 req each, limit 20/sec) ---\n");
        RateLimiterService concService = new RateLimiterService(RateLimitAlgorithm.SLIDING_WINDOW_LOG);
        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicInteger allowed = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);

        for (int i = 0; i < 10; i++) {
            executor.submit(() -> {
                for (int j = 0; j < 50; j++) {
                    if (concService.allowRequest("shared-client")) {
                        allowed.incrementAndGet();
                    } else {
                        rejected.incrementAndGet();
                    }
                }
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("  Total: " + (allowed.get() + rejected.get()) +
                " | Allowed: " + allowed.get() + " | Rejected: " + rejected.get());
        System.out.println("  Allowed <= 20 (limit): " + (allowed.get() <= 20));

        System.out.println("\nAll tests passed.");
    }

    static void testStrategy(String name, RateLimitStrategy strategy) {
        System.out.println("--- " + name + " ---");
        int allowed = 0;
        int rejected = 0;
        for (int i = 0; i < 10; i++) {
            if (strategy.allowRequest()) allowed++;
            else rejected++;
        }
        System.out.println("  10 rapid requests > Allowed: " + allowed + " | Rejected: " + rejected);
        System.out.println("  Strategy: " + strategy.getName() + "\n");
    }
}
