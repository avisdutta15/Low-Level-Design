package com.lld.lrucache.v2_ttl_lazy;

// Node for DLL -- adds expiresAtMs for TTL support
public class Node {
    int key;
    String value;
    Node prev;
    Node next;

    long createdAtMs;
    long lastAccessedMs;
    int accessCount;
    long expiresAtMs;  // Long.MAX_VALUE = no TTL

    public Node(int key, String value, long expiresAtMs) {
        this.key = key;
        this.value = value;
        this.expiresAtMs = expiresAtMs;             // absolute timestamp when entry expires
        this.createdAtMs = System.currentTimeMillis();  // used by FIFO
        this.lastAccessedMs = this.createdAtMs;         // used by LFU tiebreak
        this.accessCount = 0;                           // used by LFU
    }

    public Node(int key, String value) {
        this(key, value, Long.MAX_VALUE);
    }

    // Sentinel constructor
    Node() {
        this.key = -1;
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
