package com.lld.lrucache.v1_basic_eviction;

import java.util.HashMap;

// FIFO: evict the node with the oldest createdAtMs
// O(n) scan -- simple and correct for demonstration
public class FIFOEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        if (map.isEmpty()) return -1;

        Node victim = null;
        for (Node node : map.values()) {    // O(n) scan -- find oldest createdAtMs
            if (victim == null) {
                victim = node;
            } else if (node.createdAtMs < victim.createdAtMs) {
                victim = node;              // older node found
            }
        }
        return victim == null ? -1 : victim.key;
    }
}

