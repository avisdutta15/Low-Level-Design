package com.lld.ratelimiterv2.entities;

import com.lld.ratelimiterv2.enums.ClientType;
import com.lld.ratelimiterv2.enums.TierType;

public class ClientIdentity {
    private final String id;
    private final ClientType clientType;
    private final TierType tier;

    public ClientIdentity(String id, ClientType clientType, TierType tier) {
        this.id = id;
        this.clientType = clientType;
        this.tier = tier;
    }

    public String getId() { return id; }
    public ClientType getClientType() { return clientType; }
    public TierType getTier() { return tier; }

    /**
     * Used as the cache key in RateLimiterService.
     * Clients with the same type + tier share the same rate limit config,
     * but each gets their own limiter instance keyed by this string.
     */
    @Override
    public String toString() {
        return clientType + ":" + tier;
    }
}
