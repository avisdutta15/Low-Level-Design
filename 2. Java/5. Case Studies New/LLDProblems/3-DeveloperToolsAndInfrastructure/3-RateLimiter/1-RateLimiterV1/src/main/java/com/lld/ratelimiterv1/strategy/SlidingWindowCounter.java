package com.lld.ratelimiterv1.strategy;

// Sliding window counter: weighted average of current + previous window
// count = prevCount × overlapRatio + currentCount
// Less memory than log, smoother than fixed window
public class SlidingWindowCounter implements RateLimitStrategy {
    private final int maxRequests;
    private final long windowMs;
    private long currentWindowStart;
    private int currentCount;
    private int previousCount;

    public SlidingWindowCounter(int maxRequests, long windowMs) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.currentWindowStart = System.currentTimeMillis();
        this.currentCount = 0;
        this.previousCount = 0;
    }

    @Override
    public synchronized boolean allowRequest() {
        long now = System.currentTimeMillis();

        // Check if we've moved to a new window
        if (now - currentWindowStart >= windowMs) {
            previousCount = currentCount;
            currentCount = 0;
            currentWindowStart = currentWindowStart + windowMs;

            // If we've skipped entire windows, reset previous too
            if (now - currentWindowStart >= windowMs) {
                previousCount = 0;
                currentWindowStart = now;
            }
        }

        // Weighted count: previous window's contribution based on overlap
        double elapsedRatio = (double)(now - currentWindowStart) / windowMs;
        double overlapRatio = 1.0 - elapsedRatio;
        double estimatedCount = previousCount * overlapRatio + currentCount;

        if (estimatedCount < maxRequests) {
            currentCount++;
            return true;
        }
        return false;
    }

    @Override
    public String getName() { return "SlidingWindowCounter"; }
}
