package com.lld.lrucache.v5_generics;

import java.util.HashMap;

// LRU: evict tail of DLL -- O(1)
public class LRUEviction<K, V> implements EvictionStrategy<K, V> {

    @Override
    public K selectEviction(DoublyLinkedList<K, V> list, HashMap<K, Node<K, V>> map) {
        Node<K, V> lru = list.peekLast();
        if (lru == null) return null;
        return lru.key;
    }
}
