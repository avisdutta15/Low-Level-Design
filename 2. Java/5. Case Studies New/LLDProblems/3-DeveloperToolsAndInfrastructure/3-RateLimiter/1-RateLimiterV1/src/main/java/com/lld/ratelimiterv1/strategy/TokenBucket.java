package com.lld.ratelimiterv1.strategy;

// Token bucket: bucket holds tokens, refilled at steady rate
// Each request consumes one token. Empty bucket > reject.
// Allows bursts up to capacity, then rate-limited
// Used by AWS, Stripe, most API gateways
public class TokenBucket implements RateLimitStrategy {
    private final int maxTokens;      // bucket capacity (burst size)
    private final double refillRate;  // tokens per millisecond
    private double tokens;
    private long lastRefillTime;

    public TokenBucket(int maxTokens, double tokensPerSecond) {
        this.maxTokens = maxTokens;
        this.refillRate = tokensPerSecond / 1000.0; // convert to per-ms
        this.tokens = maxTokens; // start full
        this.lastRefillTime = System.currentTimeMillis();
    }

    @Override
    public synchronized boolean allowRequest() {
        refill();
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }

    private void refill() {
        long now = System.currentTimeMillis();
        double elapsed = now - lastRefillTime;
        double tokensToAdd = elapsed * refillRate;
        tokens = Math.min(maxTokens, tokens + tokensToAdd);
        lastRefillTime = now;
    }

    @Override
    public String getName() { return "TokenBucket"; }
}
