package com.lld.ratelimiterv2.strategy;

public class FixedWindowRateLimiter implements RateLimiter {
    private final int requestsAllowedPerWindow;
    private final int windowSizeInMs;
    private final Object lock = new Object();

    private int requestsMade;
    private long windowStartTime;

    public FixedWindowRateLimiter(int requestsAllowedPerWindow, int windowSizeInMs) {
        this.requestsAllowedPerWindow = requestsAllowedPerWindow;
        this.windowSizeInMs = windowSizeInMs;
        this.requestsMade = 0;
        this.windowStartTime = System.currentTimeMillis();
    }

    @Override
    public boolean tryAcquire() {
        synchronized (lock) {
            long now = System.currentTimeMillis();
            long elapsedMs = now - windowStartTime;

            // If elapsed time exceeds window size, reset
            if (elapsedMs >= windowSizeInMs) {
                windowStartTime = now;
                requestsMade = 0;
            }

            if (requestsMade < requestsAllowedPerWindow) {
                requestsMade++;
                return true;
            }
            return false;
        }
    }
}
