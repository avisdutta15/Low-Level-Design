package com.lld.ratelimiterv1.strategy;

// Leaky Bucket: requests queue up, processed at a fixed rate
// Bucket has a capacity (queue size). If full > reject.
// Requests "leak" out at a constant rate -- smooths burst traffic into steady output.
//
// Token Bucket vs Leaky Bucket:
//   Token Bucket: allows bursts UP TO capacity, then rate-limited
//   Leaky Bucket: NEVER allows bursts -- output is always at fixed rate
//
// Implementation: track water level (pending requests).
//   On each request: leak out processed requests based on elapsed time.
//   If water level < capacity > accept (add water). Else > reject (bucket full).
public class LeakyBucket implements RateLimitStrategy {
    private final int capacity;      // max pending requests (queue size)
    private final double leakRate;   // requests drained per millisecond
    private double waterLevel;       // current pending requests
    private long lastLeakTime;

    public LeakyBucket(int capacity, double requestsPerSecond) {
        this.capacity = capacity;
        this.leakRate = requestsPerSecond / 1000.0; // per ms
        this.waterLevel = 0;
        this.lastLeakTime = System.currentTimeMillis();
    }

    @Override
    public synchronized boolean allowRequest() {
        leak();
        if (waterLevel < capacity) {
            waterLevel += 1.0;
            return true;
        }
        return false; // bucket full -- reject
    }

    // Drain processed requests based on elapsed time
    private void leak() {
        long now = System.currentTimeMillis();
        double elapsed = now - lastLeakTime;
        double leaked = elapsed * leakRate;
        waterLevel = waterLevel - leaked;
        if(waterLevel < 0)      // if the water level becomes -ve, make it 0
            waterLevel = 0;
        lastLeakTime = now;
    }

    @Override
    public String getName() { return "LeakyBucket"; }
}
