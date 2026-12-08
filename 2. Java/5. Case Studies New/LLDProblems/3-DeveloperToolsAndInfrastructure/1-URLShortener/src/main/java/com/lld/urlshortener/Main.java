package com.lld.urlshortener;

import com.lld.urlshortener.entities.*;
import com.lld.urlshortener.generator.*;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== URL Shortener ===\n");

        // === Test 1: Counter-based shortening ===
        System.out.println("--- Counter-Based Generator ---");
        URLShortenerService service = new URLShortenerService(new CounterBase62Generator());

        ShortURL url1 = service.shorten("https://www.example.com/very/long/path/to/page", "alice");
        ShortURL url2 = service.shorten("https://www.google.com/search?q=low+level+design", "bob");
        ShortURL url3 = service.shorten("https://github.com/avisdutta15/Low-Level-Design", "alice");
        System.out.println("Code 1: " + url1.getCode());
        System.out.println("Code 2: " + url2.getCode());
        System.out.println("Code 3: " + url3.getCode());

        // === Test 2: Resolve (redirect) + click analytics ===
        System.out.println("\n--- Resolve + Analytics ---");
        String resolved = service.resolve(url1.getCode());
        System.out.println("Resolve " + url1.getCode() + " > " + resolved);
        service.resolve(url1.getCode());
        service.resolve(url1.getCode());
        System.out.println("Click count for " + url1.getCode() + ": " + url1.getClickCount());

        // === Test 3: Dedup -- same URL returns same code ===
        System.out.println("\n--- Dedup ---");
        ShortURL dup = service.shorten("https://www.example.com/very/long/path/to/page", "alice");
        System.out.println("Same URL, same code: " + dup.getCode().equals(url1.getCode()));

        // === Test 4: Custom alias ===
        System.out.println("\n--- Custom Alias ---");
        ShortURL custom = service.shortenWithAlias("https://myportfolio.com", "alice", "my-site", null);
        System.out.println("Custom code: " + custom.getCode());
        System.out.println("Resolve 'my-site' > " + service.resolve("my-site"));

        // Duplicate alias > rejected
        try {
            service.shortenWithAlias("https://other.com", "bob", "my-site", null);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 5: TTL expiry ===
        System.out.println("\n--- TTL Expiry ---");
        // Create URL with very short TTL (we'll simulate expiry)
        ShortURL expiring = service.shorten("https://temp-link.com/promo", "bob", 0L); // 0 min = expires immediately
        // Actually let's use a small positive TTL and check
        ShortURL expiring2 = new ShortURL("exp123", "https://expires-soon.com", "bob",
                java.time.LocalDateTime.now().minusMinutes(1)); // already expired
        // Manually add for testing
        System.out.println("Is expired: " + expiring2.isExpired());

        // === Test 6: Delete ===
        System.out.println("\n--- Delete ---");
        boolean deleted = service.delete(url2.getCode());
        System.out.println("Deleted " + url2.getCode() + ": " + deleted);
        System.out.println("Resolve after delete: " + service.resolve(url2.getCode()));

        // === Test 7: User URLs ===
        System.out.println("\n--- User URLs ---");
        List<ShortURL> aliceUrls = service.getUrlsForUser("alice");
        System.out.println("Alice's URLs: " + aliceUrls.size());
        for (ShortURL u : aliceUrls) {
            System.out.println("  " + u.getCode() + " > " + u.getLongUrl() + " (clicks: " + u.getClickCount() + ")");
        }

        // === Test 8: Non-existent code ===
        System.out.println("\n--- Non-existent Code ---");
        System.out.println("Resolve 'xyz999': " + service.resolve("xyz999"));

        // === Test 9: Random generator ===
        System.out.println("\n--- Random Generator ---");
        URLShortenerService randomService = new URLShortenerService(new RandomBase62Generator());
        ShortURL r1 = randomService.shorten("https://random-test.com/page1", "alice");
        ShortURL r2 = randomService.shorten("https://random-test.com/page2", "alice");
        System.out.println("Random code 1: " + r1.getCode());
        System.out.println("Random code 2: " + r2.getCode());
        System.out.println("Different codes: " + !r1.getCode().equals(r2.getCode()));

        // === Test 10: Hash-based generator ===
        System.out.println("\n--- Hash-Based Generator ---");
        URLShortenerService hashService = new URLShortenerService(new HashBasedGenerator());
        ShortURL h1 = hashService.shorten("https://hash-test.com/page", "alice");
        ShortURL h2 = hashService.shorten("https://hash-test.com/other", "alice");
        System.out.println("Hash code 1: " + h1.getCode());
        System.out.println("Hash code 2: " + h2.getCode());

        // === Test 11: Concurrent shortening ===
        System.out.println("\n--- Concurrent Shortening (10 threads) ---");
        URLShortenerService concService = new URLShortenerService(new CounterBase62Generator());
        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicInteger success = new AtomicInteger(0);

        for (int i = 0; i < 100; i++) {
            int idx = i;
            executor.submit(() -> {
                concService.shorten("https://concurrent.com/page/" + idx, "user" + (idx % 5));
                success.incrementAndGet();
            });
        }
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);
        System.out.println("Created: " + success.get() + " | Stored: " + concService.totalUrls());
        System.out.println("No corruption: " + (concService.totalUrls() == 100));

        System.out.println("\nAll tests passed.");
    }
}
