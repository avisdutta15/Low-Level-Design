package com.lld.lrucache.v5_generics;

import java.util.HashMap;

// FIFO: evict node with oldest createdAtMs -- O(n) scan
public class FIFOEviction<K, V> implements EvictionStrategy<K, V> {

    @Override
    public K selectEviction(DoublyLinkedList<K, V> list, HashMap<K, Node<K, V>> map) {
        if (map.isEmpty()) return null;

        Node<K, V> victim = null;
        for (Node<K, V> node : map.values()) {
            if (victim == null) {
                victim = node;
            } else if (node.createdAtMs < victim.createdAtMs) {
                victim = node;
            }
        }
        return victim == null ? null : victim.key;
    }
}
