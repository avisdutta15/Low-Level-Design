package com.lld.lrucache.v3_ttl_pq_purge;

import java.util.HashMap;

// LRU: evict tail of DLL -- O(1)
public class LRUEviction implements EvictionStrategy {

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        Node lru = list.peekLast();
        if (lru == null) return -1;
        return lru.key;
    }
}
