package com.lld.lrucache.v1_basic_eviction;

import java.util.HashMap;

import java.util.HashMap;

// LFU: evict the node with lowest accessCount
// Tie-break: oldest lastAccessedMs (least recently accessed among least frequent)
// O(n) scan -- acceptable for demonstration; production LFU uses frequency buckets
public class LFUEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        if (map.isEmpty()) return -1;

        Node victim = null;
        for (Node node : map.values()) {    // O(n) scan
            if (victim == null) {
                victim = node;
            } else if (node.accessCount < victim.accessCount) {
                victim = node;              // lower frequency > better eviction candidate
            } else if (node.accessCount == victim.accessCount
                    && node.lastAccessedMs < victim.lastAccessedMs) {
                victim = node;              // same freq > tiebreak by oldest access time (LRU among LFU)
            }
        }
        return victim == null ? -1 : victim.key;
    }
}
