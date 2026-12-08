package com.lld.lrucache.v3_ttl_pq_purge;

import java.util.HashMap;
import java.util.PriorityQueue;

// V3: Cache + Eviction + TTL (lazy get + PQ purge on put)
// Fixes the dead weight problem from V2:
//   On put, when full > purgeExpired() via PQ first, then strategy eviction if still full
// Ghost entry pattern: TTL updates just add new PQ entry, old becomes stale
public class Cache {
    private final int capacity;
    private final HashMap<Integer, Node> map;
    private final DoublyLinkedList list;
    private final EvictionStrategy strategy;
    private final PriorityQueue<ExpiryEntry> expiryPQ;

    public Cache(int capacity, EvictionStrategy strategy) {
        this.capacity = capacity;
        this.map = new HashMap<>();
        this.list = new DoublyLinkedList();
        this.strategy = strategy;
        this.expiryPQ = new PriorityQueue<>((a, b) -> Long.compare(a.expiresAtMs, b.expiresAtMs));
    }

    public String get(int key) {
        Node node = map.get(key);
        if (node == null) return null;              // cache miss

        // Lazy TTL check on access
        if (node.hasExpired()) {
            map.remove(key);                        // purge from map
            list.remove(node);                      // unlink from DLL
            strategy.onRemove(key);                 // notify strategy
            System.out.println("[TTL Purge] key=" + key + " expired (lazy get)");
            return null;                            // treat as miss
        }

        node.touch();                               // refresh metadata
        list.moveToFront(node);                     // promote to MRU
        strategy.onAccess(key);
        return node.value;
    }

    public void put(int key, String value, long ttlMs) {
        long expiresAt = (ttlMs <= 0) ? Long.MAX_VALUE : System.currentTimeMillis() + ttlMs;

        Node existing = map.get(key);
        if (existing != null) {                     // key exists > update in place
            existing.value = value;
            existing.expiresAtMs = expiresAt;       // refresh TTL
            existing.touch();
            list.moveToFront(existing);
            strategy.onAccess(key);
            // Ghost entry pattern: old PQ entry becomes stale (mismatched expiresAtMs),
            // new one added -- purgeExpired() will skip the stale entry later
            if (ttlMs > 0) expiryPQ.offer(new ExpiryEntry(key, expiresAt));
            return;
        }

        // When full: purge expired first (fixes dead weight), then strategy eviction if still full
        if (map.size() >= capacity) {
            purgeExpired();                         // clean dead weight via PQ
            if (map.size() >= capacity) {           // still full > ask strategy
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
        }

        Node newNode = new Node(key, value, expiresAt);
        map.put(key, newNode);
        list.addFirst(newNode);                     // MRU position
        strategy.onInsert(key);
        if (ttlMs > 0) expiryPQ.offer(new ExpiryEntry(key, expiresAt));  // track expiry
    }

    public void put(int key, String value) {
        put(key, value, 0);
    }

    public String remove(int key) {
        Node node = map.remove(key);
        if (node == null) return null;              // key wasn't in cache
        list.remove(node);                          // unlink from DLL
        strategy.onRemove(key);                     // PQ entry becomes ghost -- cleaned on next purge
        return node.value;
    }

    public int size() {
        return map.size();
    }

    // PQ-based purge -- handles 4 states: Ghost, Stale, Expired, Alive
    private void purgeExpired() {
        long now = System.currentTimeMillis();
        while (!expiryPQ.isEmpty()) {
            ExpiryEntry top = expiryPQ.peek();
            Node node = map.get(top.key);

            if (node == null) {
                // Ghost: key already removed (evicted or manual remove)
                expiryPQ.poll();
            } else if (node.expiresAtMs != top.expiresAtMs) {
                // Stale: TTL was updated, this is the old PQ entry
                expiryPQ.poll();
            } else if (top.expiresAtMs < now) {
                // Expired: remove dead weight
                expiryPQ.poll();
                map.remove(top.key);
                list.remove(node);
                System.out.println("[TTL Purge] key=" + top.key + " expired (PQ purge)");
            } else {
                // Alive: soonest-to-expire is still valid -- stop
                break;
            }
        }
    }
}
