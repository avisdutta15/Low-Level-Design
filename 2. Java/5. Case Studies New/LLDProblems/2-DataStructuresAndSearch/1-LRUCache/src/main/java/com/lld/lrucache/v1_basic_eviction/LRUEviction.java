package com.lld.lrucache.v1_basic_eviction;

import java.util.HashMap;

// LRU: evict tail of DLL -- O(1)
// DLL tail is the least recently used since get()/put() moveToFront
public class LRUEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        Node lru = list.peekLast();         // tail of DLL = least recently used
        if (lru == null) return -1;
        return lru.key;                     // O(1) -- DLL tail is always the LRU node
    }
}
