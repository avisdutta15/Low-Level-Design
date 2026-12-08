package com.lld.lrucache.v3_ttl_pq_purge;

import java.util.HashMap;

// Strategy interface -- returns key of node to evict, or -1 if nothing to evict
// Default lifecycle hooks for strategies that maintain internal state (e.g., LFU frequency buckets)
public interface EvictionStrategy {
    int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map);

    // Called when a key is accessed (get or put-update). Default no-op.
    default void onAccess(int key) {}

    // Called when a new key is inserted. Default no-op.
    default void onInsert(int key) {}

    // Called when a key is removed (eviction or manual remove). Default no-op.
    default void onRemove(int key) {}
}
