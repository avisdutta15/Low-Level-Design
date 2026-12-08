package com.lld.ratelimiterv2.strategy;

import java.util.LinkedList;
import java.util.Queue;

public class SlidingWindowLogRateLimiter implements RateLimiter {
    private final int requestsAllowedPerWindow;
    private final int windowSizeInMs;
    private final Object lock = new Object();
    private final Queue<Long> requestTimestamps = new LinkedList<>();

    public SlidingWindowLogRateLimiter(int requestsAllowedPerWindow, int windowSizeInMs) {
        this.requestsAllowedPerWindow = requestsAllowedPerWindow;
        this.windowSizeInMs = windowSizeInMs;
    }

    @Override
    public boolean tryAcquire() {
        synchronized (lock) {
            long now = System.currentTimeMillis();

            // Remove timestamps outside the window
            while (!requestTimestamps.isEmpty() && (now - requestTimestamps.peek()) > windowSizeInMs) {
                requestTimestamps.poll();
            }

            if (requestTimestamps.size() < requestsAllowedPerWindow) {
                requestTimestamps.add(now);
                return true;
            }
            return false;
        }
    }
}
