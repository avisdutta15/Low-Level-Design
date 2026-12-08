package com.lld.ratelimiterv1.strategy;

import java.util.LinkedList;

// Sliding window log: stores timestamp of every request
// Accurate but memory-heavy for high-throughput APIs
public class SlidingWindowLog implements RateLimitStrategy {
    private final int maxRequests;
    private final long windowMs;
    private final LinkedList<Long> requestLog = new LinkedList<>();

    public SlidingWindowLog(int maxRequests, long windowMs) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
    }

    @Override
    public synchronized boolean allowRequest() {
        long now = System.currentTimeMillis();
        long cutoff = now - windowMs;

        // Remove timestamps outside the window
        while (!requestLog.isEmpty() && requestLog.peekFirst() <= cutoff) {
            requestLog.pollFirst();
        }

        if (requestLog.size() < maxRequests) {
            requestLog.addLast(now);
            return true;
        }
        return false;
    }

    @Override
    public String getName() { return "SlidingWindowLog"; }
}
