package com.lld.lrucache.v5_generics;

// Generic PQ entry -- tracks key K + its expected expiresAtMs
public class ExpiryEntry<K> {
    K key;
    long expiresAtMs;

    public ExpiryEntry(K key, long expiresAtMs) {
        this.key = key;
        this.expiresAtMs = expiresAtMs;
    }
}
