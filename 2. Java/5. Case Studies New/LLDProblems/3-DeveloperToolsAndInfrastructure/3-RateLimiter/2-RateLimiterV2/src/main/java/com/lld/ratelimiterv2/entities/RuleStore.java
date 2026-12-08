package com.lld.ratelimiterv2.entities;

import com.lld.ratelimiterv2.enums.ClientType;
import com.lld.ratelimiterv2.enums.RateLimitAlgorithm;

/**
 * Looks up the rate limit rule for a given client identity.
 * In production this would read from a DB or config service.
 */
public class RuleStore {

    public RateLimitRule getRule(ClientIdentity client) {
        // IP-based clients get a fixed window
        if (client.getClientType() == ClientType.IP) {
            RateLimitRule rule = new RateLimitRule();
            rule.setAlgorithm(RateLimitAlgorithm.FIXED_WINDOW);
            rule.setRequestsAllowedPerWindow(10);
            rule.setWindowSizeInMs(1000);
            return rule;
        }

        // Tier-based rules
        return switch (client.getTier()) {
            case PREMIUM -> {
                RateLimitRule rule = new RateLimitRule();
                rule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
                rule.setBucketLimit(1000);
                rule.setTokensToRefillPerCycle(10);
                rule.setRefillIntervalMs(100);
                yield rule;
            }
            case INTERNAL -> {
                RateLimitRule rule = new RateLimitRule();
                rule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
                rule.setBucketLimit(10000);
                rule.setTokensToRefillPerCycle(100);
                rule.setRefillIntervalMs(100);
                yield rule;
            }
            default -> { // FREE
                RateLimitRule rule = new RateLimitRule();
                rule.setAlgorithm(RateLimitAlgorithm.TOKEN_BUCKET);
                rule.setBucketLimit(5);
                rule.setTokensToRefillPerCycle(1);
                rule.setRefillIntervalMs(1000);
                yield rule;
            }
        };
    }
}
