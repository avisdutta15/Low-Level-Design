package com.lld.lrucache.v2_ttl_lazy;

import java.util.HashMap;

// V2: Cache + Eviction + TTL (lazy eviction at get() only)
// Expired entries are only removed when accessed -- they hold capacity as dead weight
// This is the simplest TTL approach but wastes slots on expired-but-unaccessed entries
public class Cache {
    private final int capacity;
    private final HashMap<Integer, Node> map;
    private final DoublyLinkedList list;
    private final EvictionStrategy strategy;

    public Cache(int capacity, EvictionStrategy strategy) {
        this.capacity = capacity;
        this.map = new HashMap<>();
        this.list = new DoublyLinkedList();
        this.strategy = strategy;
    }

    public String get(int key) {
        Node node = map.get(key);
        if (node == null) return null;              // cache miss

        // Lazy TTL check -- expired entries discovered only on access
        // Dead weight problem: expired entries that are never accessed still occupy capacity
        if (node.hasExpired()) {
            map.remove(key);                        // purge from map
            list.remove(node);                      // unlink from DLL
            strategy.onRemove(key);                 // notify strategy
            System.out.println("[TTL Purge] key=" + key + " expired (lazy)");
            return null;                            // treat as cache miss
        }

        node.touch();                               // refresh metadata
        list.moveToFront(node);                     // promote to MRU
        strategy.onAccess(key);
        return node.value;
    }

    public void put(int key, String value, long ttlMs) {
        long expiresAt = (ttlMs <= 0) ? Long.MAX_VALUE : System.currentTimeMillis() + ttlMs;
        // ttlMs <= 0 means no TTL > never expires

        Node existing = map.get(key);
        if (existing != null) {                     // key exists > update in place
            existing.value = value;
            existing.expiresAtMs = expiresAt;       // refresh TTL
            existing.touch();
            list.moveToFront(existing);             // promote to MRU
            strategy.onAccess(key);
            return;
        }

        // Eviction: strategy decides who to evict
        // Note: expired entries holding capacity = dead weight problem
        // They won't be cleaned until accessed (lazy) -- a valid entry might get evicted
        // instead of an already-expired one. V3 fixes this with PQ purge.
        if (map.size() >= capacity) {
            int victimKey = strategy.selectEviction(list, map);
            if (victimKey != -1) {
                Node victim = map.remove(victimKey);
                if (victim != null) {
                    list.remove(victim);
                    strategy.onRemove(victimKey);
                    System.out.println("[Evict:" + strategy.getClass().getSimpleName() + "] key=" + victimKey);
                }
            }
        }

        Node newNode = new Node(key, value, expiresAt);
        map.put(key, newNode);
        list.addFirst(newNode);                     // MRU position
        strategy.onInsert(key);
    }

    // No TTL overload
    public void put(int key, String value) {
        put(key, value, 0);
    }

    public String remove(int key) {
        Node node = map.remove(key);
        if (node == null) return null;              // key wasn't in cache
        list.remove(node);                          // unlink from DLL
        strategy.onRemove(key);                     // notify strategy
        return node.value;
    }

    public int size() {
        return map.size();
    }
}
