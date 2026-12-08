package com.lld.ratelimiterv1.entities;

import com.lld.ratelimiterv1.enums.RateLimitAlgorithm;
import com.lld.ratelimiterv1.strategy.*;

public class RateLimiterFactory {

    public static RateLimitStrategy create(RateLimitAlgorithm algorithm) {
        return switch (algorithm) {
            case FIXED_WINDOW -> new FixedWindowCounter(10, 1000);
            case SLIDING_WINDOW_LOG -> new SlidingWindowLog(10, 1000);
            case SLIDING_WINDOW_COUNTER -> new SlidingWindowCounter(10, 1000);
            case TOKEN_BUCKET -> new TokenBucket(10, 5);
            case LEAKY_BUCKET -> new LeakyBucket(10, 5);
        };
    }
}
