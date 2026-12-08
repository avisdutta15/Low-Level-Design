package com.lld.lrucache.v4_thread_safe;

// PQ entry -- tracks key + its expected expiresAtMs
public class ExpiryEntry {
    int key;
    long expiresAtMs;

    public ExpiryEntry(int key, long expiresAtMs) {
        this.key = key;
        this.expiresAtMs = expiresAtMs;
    }
}
