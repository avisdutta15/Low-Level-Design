package com.lld.lrucache.v5_generics;

import java.util.HashMap;

// LFU: evict node with lowest accessCount; tie-break by oldest lastAccessedMs
// O(n) scan
public class LFUEviction<K, V> implements EvictionStrategy<K, V> {

    @Override
    public K selectEviction(DoublyLinkedList<K, V> list, HashMap<K, Node<K, V>> map) {
        if (map.isEmpty()) return null;

        Node<K, V> victim = null;
        for (Node<K, V> node : map.values()) {
            if (victim == null) {
                victim = node;
            } else if (node.accessCount < victim.accessCount) {
                victim = node;
            } else if (node.accessCount == victim.accessCount
                       && node.lastAccessedMs < victim.lastAccessedMs) {
                victim = node;
            }
        }
        return victim == null ? null : victim.key;
    }
}
