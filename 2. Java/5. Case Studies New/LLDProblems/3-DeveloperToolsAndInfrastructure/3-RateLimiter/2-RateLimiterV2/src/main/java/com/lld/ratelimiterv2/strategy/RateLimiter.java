package com.lld.ratelimiterv2.strategy;

// Strategy Pattern
public interface RateLimiter {
    boolean tryAcquire();
}
