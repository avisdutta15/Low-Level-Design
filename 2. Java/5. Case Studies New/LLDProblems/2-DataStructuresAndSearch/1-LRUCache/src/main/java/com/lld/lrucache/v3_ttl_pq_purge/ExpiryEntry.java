package com.lld.lrucache.v3_ttl_pq_purge;

// PQ entry -- tracks key + its expected expiresAtMs
// Ghost entry pattern: when TTL is updated, old entry becomes stale
public class ExpiryEntry {
    int key;
    long expiresAtMs;

    public ExpiryEntry(int key, long expiresAtMs) {
        this.key = key;
        this.expiresAtMs = expiresAtMs;
    }
}
