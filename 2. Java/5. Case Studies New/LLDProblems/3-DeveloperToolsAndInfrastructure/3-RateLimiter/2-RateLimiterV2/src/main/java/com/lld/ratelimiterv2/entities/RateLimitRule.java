package com.lld.ratelimiterv2.entities;

import com.lld.ratelimiterv2.enums.RateLimitAlgorithm;

/**
 * Configuration object: which algorithm + its params.
 * Created by RuleStore, consumed by RateLimiterFactory.
 */
public class RateLimitRule {
    private RateLimitAlgorithm algorithm;

    // Token Bucket
    private int tokensToRefillPerCycle;
    private int refillIntervalMs;
    private int bucketLimit;

    // Fixed / Sliding Window
    private int requestsAllowedPerWindow;
    private int windowSizeInMs;

    // Leaky Bucket
    private int outflowTokens;
    private int leakIntervalMs;

    public RateLimitAlgorithm getAlgorithm() { return algorithm; }
    public void setAlgorithm(RateLimitAlgorithm algorithm) { this.algorithm = algorithm; }

    public int getTokensToRefillPerCycle() { return tokensToRefillPerCycle; }
    public void setTokensToRefillPerCycle(int v) { this.tokensToRefillPerCycle = v; }

    public int getRefillIntervalMs() { return refillIntervalMs; }
    public void setRefillIntervalMs(int v) { this.refillIntervalMs = v; }

    public int getBucketLimit() { return bucketLimit; }
    public void setBucketLimit(int v) { this.bucketLimit = v; }

    public int getRequestsAllowedPerWindow() { return requestsAllowedPerWindow; }
    public void setRequestsAllowedPerWindow(int v) { this.requestsAllowedPerWindow = v; }

    public int getWindowSizeInMs() { return windowSizeInMs; }
    public void setWindowSizeInMs(int v) { this.windowSizeInMs = v; }

    public int getOutflowTokens() { return outflowTokens; }
    public void setOutflowTokens(int v) { this.outflowTokens = v; }

    public int getLeakIntervalMs() { return leakIntervalMs; }
    public void setLeakIntervalMs(int v) { this.leakIntervalMs = v; }
}
