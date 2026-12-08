package com.lld.ratelimiterv2.entities;

import com.lld.ratelimiterv2.strategy.*;

/**
 * Creates a RateLimiter from a RateLimitRule.
 */
public class RateLimiterFactory {

    public static RateLimiter create(RateLimitRule rule) {
        return switch (rule.getAlgorithm()) {
            case TOKEN_BUCKET -> new TokenBucketRateLimiter(
                    rule.getTokensToRefillPerCycle(),
                    rule.getRefillIntervalMs(),
                    rule.getBucketLimit()
            );
            case LEAKY_BUCKET -> new LeakyBucketRateLimiter(
                    rule.getOutflowTokens(),
                    rule.getLeakIntervalMs(),
                    rule.getBucketLimit()
            );
            case FIXED_WINDOW -> new FixedWindowRateLimiter(
                    rule.getRequestsAllowedPerWindow(),
                    rule.getWindowSizeInMs()
            );
            case SLIDING_WINDOW -> new SlidingWindowLogRateLimiter(
                    rule.getRequestsAllowedPerWindow(),
                    rule.getWindowSizeInMs()
            );
        };
    }
}
