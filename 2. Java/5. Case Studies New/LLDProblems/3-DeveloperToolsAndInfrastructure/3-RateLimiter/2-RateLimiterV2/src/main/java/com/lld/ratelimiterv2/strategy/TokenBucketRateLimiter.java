package com.lld.ratelimiterv2.strategy;

/*
 * Token Bucket: bucket holds tokens, refilled in discrete cycles.
 * Each request consumes one token. Empty bucket > reject.
 * Allows bursts up to capacity, then rate-limited.
 *
 * Key Logic -- cyclesPassed Calculation:
 *   Instead of multiplying time by a continuous rate, we divide:
 *     cyclesPassed = elapsedMs / refillIntervalMs
 *   If interval is 1000ms and 2500ms have passed, cyclesPassed = 2.
 *
 * Time Drift Prevention:
 *   If we set lastRefillTime = now, we lose the extra 500ms
 *   (2500ms elapsed vs 2000ms accounted for).
 *   By doing lastRefillTime += cyclesPassed * refillIntervalMs,
 *   the "remainder" 500ms stays for the next call -- mathematically
 *   precise over long periods.
 */
public class TokenBucketRateLimiter implements RateLimiter {
    private final int refillIntervalMs;
    private final int tokensToRefillPerCycle;
    private final int bucketLimit;
    private final Object lock = new Object();

    private long lastRefillTime;
    private int tokens;

    public TokenBucketRateLimiter(int tokensToRefillPerCycle, int refillIntervalMs, int bucketLimit) {
        this.bucketLimit = bucketLimit;
        this.refillIntervalMs = refillIntervalMs;
        this.tokensToRefillPerCycle = tokensToRefillPerCycle;
        this.lastRefillTime = System.currentTimeMillis();
        this.tokens = bucketLimit; // start with a full bucket
    }

    @Override
    public boolean tryAcquire() {
        synchronized (lock) {
            refill();
            if (tokens > 0) {
                tokens--;
                return true;
            }
            return false;
        }
    }

    private void refill() {
        long now = System.currentTimeMillis();
        long elapsedMs = now - lastRefillTime;

        if (elapsedMs >= refillIntervalMs) {
            int cyclesPassed = (int) (elapsedMs / refillIntervalMs);
            int tokensToAdd = cyclesPassed * tokensToRefillPerCycle;

            if (tokensToAdd > 0) {
                tokens = Math.min(bucketLimit, tokens + tokensToAdd);
                // Advance by exact cycles -- remainder stays for next call (drift prevention)
                lastRefillTime += (long) cyclesPassed * refillIntervalMs;
            }
        }
    }
}
