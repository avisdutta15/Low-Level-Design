package com.lld.ratelimiterv2.entities;

import com.lld.ratelimiterv2.strategy.RateLimiter;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-client rate limiting.
 * On first request from a client: looks up rule from RuleStore, creates a limiter, caches it.
 * Subsequent requests use the cached limiter.
 *
 * No Supplier/lambda -- the RuleStore + Factory handle creation.
 */
public class RateLimiterService {
    private final ConcurrentHashMap<String, RateLimiter> cache = new ConcurrentHashMap<>();
    private final RuleStore ruleStore;

    public RateLimiterService(RuleStore ruleStore) {
        this.ruleStore = ruleStore;
    }

    public boolean isAllowed(ClientIdentity client) {
        String key = client.toString();

        RateLimiter limiter = cache.get(key);
        if (limiter == null) {
            RateLimitRule rule = ruleStore.getRule(client);
            limiter = RateLimiterFactory.create(rule);
            RateLimiter existing = cache.putIfAbsent(key, limiter);
            if (existing != null) limiter = existing; // another thread created it first
        }

        return limiter.tryAcquire();
    }
}
