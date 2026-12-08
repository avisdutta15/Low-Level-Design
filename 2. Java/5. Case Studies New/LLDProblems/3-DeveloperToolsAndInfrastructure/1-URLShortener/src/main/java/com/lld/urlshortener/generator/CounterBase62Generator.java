package com.lld.urlshortener.generator;

import java.util.concurrent.atomic.AtomicLong;

// Counter-based: AtomicLong > base62 encode
// Guaranteed unique, no collision check, O(1)
// 6 chars base62 = 62^6 = ~56 billion unique codes
public class CounterBase62Generator implements CodeGenerator {
    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final AtomicLong counter = new AtomicLong(100000); // start at 100000 to ensure 3+ char codes

    @Override
    public String generate(String longUrl) {
        long id = counter.incrementAndGet();
        return encode(id);
    }

    private String encode(long num) {
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            sb.append(BASE62.charAt((int)(num % 62)));
            num /= 62;
        }
        return sb.reverse().toString();
    }
}
