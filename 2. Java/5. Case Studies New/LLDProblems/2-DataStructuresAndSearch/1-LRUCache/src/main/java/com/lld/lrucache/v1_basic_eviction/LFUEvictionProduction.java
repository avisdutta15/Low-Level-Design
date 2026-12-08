package com.lld.lrucache.v1_basic_eviction;

import java.util.HashMap;
import java.util.LinkedHashSet;

/**
 * O(1) LFU Eviction using frequency buckets.
 *
 * Data structures:
 *   keyFreq:     Map<key, currentFreq>        -- which frequency this key is at
 *   freqBucket:  Map<freq, LinkedHashSet<key>> -- all keys at this frequency
 *                LinkedHashSet preserves insertion order > LRU tiebreak among same-freq keys
 *   minFreq:     int -- the lowest non-empty frequency (eviction target)
 *
 * Operations:
 *   onInsert(key):  add to bucket[1], set keyFreq[key]=1, minFreq=1           > O(1)
 *   onAccess(key):  move from bucket[f] to bucket[f+1], update minFreq        > O(1)
 *   onRemove(key):  remove from bucket[f], clean up                           > O(1)
 *   selectEviction: remove first key from bucket[minFreq]                     > O(1)
 *                   (LinkedHashSet.iterator().next() = oldest insertion = LRU tiebreak)
 */
public class LFUEvictionProduction implements EvictionStrategy {
    private final HashMap<Integer, Integer> keyFreq = new HashMap<>();          // key > freq
    private final HashMap<Integer, LinkedHashSet<Integer>> freqBucket = new HashMap<>(); // freq > keys
    private int minFreq = 0;

    @Override
    public int selectEviction(DoublyLinkedList list, HashMap<Integer, Node> map) {
        if (minFreq == 0 || !freqBucket.containsKey(minFreq)) return -1;

        LinkedHashSet<Integer> bucket = freqBucket.get(minFreq);    // get the bucket with min freq
        if (bucket == null || bucket.isEmpty()) return -1;          // if bucket is empty return -1

        // First element = oldest insertion at this freq = LRU tiebreak
        int victimKey = bucket.iterator().next();
        bucket.remove(victimKey);
        if (bucket.isEmpty()) freqBucket.remove(minFreq);
        keyFreq.remove(victimKey);
        return victimKey;
    }

    @Override
    public void onInsert(int key) {
        keyFreq.put(key, 1);
        freqBucket.computeIfAbsent(1, k -> new LinkedHashSet<>()).add(key);
        minFreq = 1; // new key always starts at freq 1 -- new minimum
    }

    @Override
    public void onAccess(int key) {
        if (!keyFreq.containsKey(key)) return;

        int freq = keyFreq.get(key);
        int newFreq = freq + 1;

        // Remove from current bucket
        LinkedHashSet<Integer> currentBucket = freqBucket.get(freq);
        if (currentBucket != null) {
            currentBucket.remove(key);
            if (currentBucket.isEmpty()) {
                freqBucket.remove(freq);
                // If we just emptied the minFreq bucket, bump minFreq
                if (freq == minFreq) minFreq = newFreq;
            }
        }

        // Add to next bucket
        keyFreq.put(key, newFreq);
        freqBucket.computeIfAbsent(newFreq, k -> new LinkedHashSet<>()).add(key);
    }

    @Override
    public void onRemove(int key) {
        if (!keyFreq.containsKey(key)) return;

        int freq = keyFreq.remove(key);
        LinkedHashSet<Integer> bucket = freqBucket.get(freq);
        if (bucket != null) {
            bucket.remove(key);
            if (bucket.isEmpty()) freqBucket.remove(freq);
        }
    }
}