package com.lld.ratelimiterv2.strategy;

/*
 * Leaky Bucket: requests add water to a bucket. Water leaks at a fixed rate.
 * If adding a request would overflow the bucket > reject.
 * NEVER allows bursts -- output is always at a steady rate.
 *
 * Leak rate is calculated as: outflowTokens / leakIntervalMs (per ms).
 * We use double for water level to support continuous (fractional) draining.
 * Since the leak is continuous, setting lastLeakTime = now is safe here
 * (unlike TokenBucket which uses discrete cycles).
 */
public class LeakyBucketRateLimiter implements RateLimiter {
    private final int maxBucketCapacity;   // bucket size (burst limit)
    private final int outflowTokens;       // e.g., 10 requests...
    private final int leakIntervalMs;      // ...per 1000 ms
    private final Object lock = new Object();

    private double currentWaterLevel;
    private long lastLeakTime;

    public LeakyBucketRateLimiter(int outflowTokens, int leakIntervalMs, int bucketLimit) {
        this.outflowTokens = outflowTokens;
        this.leakIntervalMs = leakIntervalMs;
        this.maxBucketCapacity = bucketLimit;
        this.currentWaterLevel = 0;
        this.lastLeakTime = System.currentTimeMillis();
    }

    @Override
    public boolean tryAcquire() {
        synchronized (lock) {
            leak();
            if ((currentWaterLevel + 1) <= maxBucketCapacity) {
                currentWaterLevel++;
                return true;
            }
            return false; // bucket full (overflow)
        }
    }

    private void leak() {
        long now = System.currentTimeMillis();
        long elapsedMs = now - lastLeakTime;
        if (elapsedMs <= 0) return;

        // Leak rate per millisecond
        double leakRatePerMs = (double) outflowTokens / leakIntervalMs;
        double waterToDrain = elapsedMs * leakRatePerMs;

        if (waterToDrain > 0) {
            currentWaterLevel = Math.max(0, currentWaterLevel - waterToDrain);
            // Continuous flow -- safe to set to now (unlike discrete-cycle TokenBucket)
            lastLeakTime = now;
        }
    }
}
