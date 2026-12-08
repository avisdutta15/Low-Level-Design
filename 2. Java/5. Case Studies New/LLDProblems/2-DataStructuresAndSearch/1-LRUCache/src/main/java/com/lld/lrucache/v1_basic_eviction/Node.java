package com.lld.lrucache.v1_basic_eviction;

// Node for DLL -- int key, String value, metadata for eviction strategies
public class Node {
    int key;
    String value;
    Node prev;
    Node next;

    long createdAtMs;       // used by FIFO
    long lastAccessedMs;    // used by LFU tiebreak
    int accessCount;        // used by LFU

    public Node(int key, String value) {
        this.key = key;
        this.value = value;
        this.createdAtMs = System.currentTimeMillis();
        this.lastAccessedMs = this.createdAtMs;
        this.accessCount = 0;
    }

    // Sentinel constructor -- dummy head/tail nodes
    Node() {
        this.key = -1;
        this.value = null;
    }

    // Update access metadata -- called on every get/put-update
    public void touch() {
        this.lastAccessedMs = System.currentTimeMillis();
        this.accessCount++;
    }
}
