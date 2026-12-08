package com.lld.lrucache.v5_generics;

import java.util.HashMap;

// Generic strategy interface -- returns key K to evict, or null if nothing to evict
// Default lifecycle hooks for strategies that maintain internal state (e.g., LFU frequency buckets)
public interface EvictionStrategy<K, V> {
    K selectEviction(DoublyLinkedList<K, V> list, HashMap<K, Node<K, V>> map);

    // Called when a key is accessed (get or put-update). Default no-op.
    default void onAccess(K key) {}

    // Called when a new key is inserted. Default no-op.
    default void onInsert(K key) {}

    // Called when a key is removed (eviction or manual remove). Default no-op.
    default void onRemove(K key) {}
}
