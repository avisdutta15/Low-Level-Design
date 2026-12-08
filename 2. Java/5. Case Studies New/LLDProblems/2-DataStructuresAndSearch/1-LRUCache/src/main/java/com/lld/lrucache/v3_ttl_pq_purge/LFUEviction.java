package com.lld.lrucache.v3_ttl_pq_purge;

import java.util.HashMap;

// LFU: evict node with lowest accessCount; tie-break by oldest lastAccessedMs
// O(n) scan
public class LFUEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        if (map.isEmpty()) return -1;

        Node victim = null;
        for (Node node : map.values()) {
            if (victim == null) {
                victim = node;
            } else if (node.accessCount < victim.accessCount) {
                victim = node;
            } else if (node.accessCount == victim.accessCount
                       && node.lastAccessedMs < victim.lastAccessedMs) {
                victim = node;
            }
        }
        return victim == null ? -1 : victim.key;
    }
}
