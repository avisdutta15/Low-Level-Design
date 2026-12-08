package com.lld.ratelimiterv1.strategy;

// Fixed window: divide time into intervals, count per interval
// Simple but has boundary burst problem
public class FixedWindowCounter implements RateLimitStrategy {
    private final int maxRequests;
    private final long windowMs;
    private long windowStart;
    private int count;

    public FixedWindowCounter(int maxRequests, long windowMs) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.windowStart = System.currentTimeMillis();
        this.count = 0;
    }

    @Override
    public synchronized boolean allowRequest() {
        long now = System.currentTimeMillis();
        if (now - windowStart >= windowMs) {
            windowStart = now;
            count = 0;
        }
        if (count < maxRequests) {
            count++;
            return true;
        }
        return false;
    }

    @Override
    public String getName() { return "FixedWindow"; }
}
