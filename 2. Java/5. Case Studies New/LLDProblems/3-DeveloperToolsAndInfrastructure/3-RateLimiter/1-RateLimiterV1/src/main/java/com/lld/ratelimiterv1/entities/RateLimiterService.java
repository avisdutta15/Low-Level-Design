package com.lld.ratelimiterv1.entities;

import com.lld.ratelimiterv1.enums.RateLimitAlgorithm;
import com.lld.ratelimiterv1.strategy.RateLimitStrategy;

import java.util.concurrent.ConcurrentHashMap;

// Manages per-client rate limiters
// Each client gets their own strategy instance (isolated counters)
public class RateLimiterService {
    private final ConcurrentHashMap<String, RateLimitStrategy> clientLimiters = new ConcurrentHashMap<>();
    private final RateLimitAlgorithm algorithm;

    public RateLimiterService(RateLimitAlgorithm algorithm) {
        this.algorithm = algorithm;
    }

    public boolean allowRequest(String clientId) {
        RateLimitStrategy limiter = clientLimiters.get(clientId);
        if (limiter == null) {
            limiter = RateLimiterFactory.create(algorithm);
            RateLimitStrategy existing = clientLimiters.putIfAbsent(clientId, limiter);
            if (existing != null) limiter = existing; // another thread created it first
        }
        return limiter.allowRequest();
    }

    public int totalClients() { return clientLimiters.size(); }
}
