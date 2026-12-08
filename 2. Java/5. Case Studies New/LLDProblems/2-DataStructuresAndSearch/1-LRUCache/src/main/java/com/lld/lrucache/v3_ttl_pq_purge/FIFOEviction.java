package com.lld.lrucache.v3_ttl_pq_purge;

import java.util.HashMap;

// FIFO: evict node with oldest createdAtMs -- O(n) scan
public class FIFOEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        if (map.isEmpty()) return -1;

        Node victim = null;
        for (Node node : map.values()) {
            if (victim == null) {
                victim = node;
            } else if (node.createdAtMs < victim.createdAtMs) {
                victim = node;
            }
        }
        return victim == null ? -1 : victim.key;
    }
}
