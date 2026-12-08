package com.lld.lrucache.v1_basic_eviction;

import java.util.HashMap;

// V1: Basic Cache -- DLL + HashMap + Pluggable Eviction Strategy
// int key, String value -- no TTL, no generics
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
        if (node == null) return null;      // cache miss
        node.touch();                       // update lastAccessedMs + accessCount
        list.moveToFront(node);             // mark as most recently used
        strategy.onAccess(key);             // let strategy update its internal state (e.g. LFU freq bump)
        return node.value;
    }

    public void put(int key, String value) {
        Node existing = map.get(key);
        if (existing != null) {             // key already in cache > update in place
            existing.value = value;
            existing.touch();               // refresh metadata
            list.moveToFront(existing);     // promote to MRU
            strategy.onAccess(key);
            return;
        }

        if (map.size() >= capacity) {       // cache full > need to evict
            int victimKey = strategy.selectEviction(list, map);  // ask strategy who to evict
            if (victimKey != -1) {
                Node victim = map.remove(victimKey);    // remove from map
                if (victim != null) {
                    list.remove(victim);                // remove from DLL
                    strategy.onRemove(victimKey);       // let strategy clean up (e.g. LFU freq bucket)
                    System.out.println("[Evict:" + strategy.getClass().getSimpleName() + "] key=" + victimKey);
                }
            }
        }

        Node newNode = new Node(key, value);
        map.put(key, newNode);              // add to map for O(1) lookup
        list.addFirst(newNode);             // add to DLL head (MRU position)
        strategy.onInsert(key);             // notify strategy of new key (e.g. LFU sets freq=1)
    }

    public String remove(int key) {
        Node node = map.remove(key);        // remove from map
        if (node == null) return null;       // key wasn't in cache
        list.remove(node);                   // unlink from DLL
        strategy.onRemove(key);              // let strategy clean up
        return node.value;
    }

    public int size() {
        return map.size();
    }
}
