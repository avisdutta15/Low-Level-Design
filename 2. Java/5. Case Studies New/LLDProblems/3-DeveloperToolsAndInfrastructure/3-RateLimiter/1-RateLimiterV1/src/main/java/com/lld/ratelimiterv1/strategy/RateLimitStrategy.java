package com.lld.ratelimiterv1.strategy;

public interface RateLimitStrategy {
    boolean allowRequest();
    String getName();
}
