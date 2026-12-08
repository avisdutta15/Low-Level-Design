package com.lld.lrucache.v5_generics;

// Generic Node<K, V> for DLL -- full metadata for eviction + TTL
public class Node<K, V> {
    K key;
    V value;
    Node<K, V> prev;
    Node<K, V> next;

    long createdAtMs;
    long lastAccessedMs;
    int accessCount;
    long expiresAtMs;  // Long.MAX_VALUE = no TTL

    public Node(K key, V value, long expiresAtMs) {
        this.key = key;
        this.value = value;
        this.expiresAtMs = expiresAtMs;             // absolute timestamp
        this.createdAtMs = System.currentTimeMillis();  // used by FIFO
        this.lastAccessedMs = this.createdAtMs;         // used by LFU tiebreak
        this.accessCount = 0;                           // used by LFU
    }

    public Node(K key, V value) {
        this(key, value, Long.MAX_VALUE);
    }

    // Sentinel constructor -- generic version uses null instead of -1
    Node() {
        this.key = null;
        this.value = null;
        this.expiresAtMs = Long.MAX_VALUE;
    }

    public void touch() {
        this.lastAccessedMs = System.currentTimeMillis();
        this.accessCount++;
    }

    public boolean hasExpired() {
        return System.currentTimeMillis() > expiresAtMs;
    }
}
