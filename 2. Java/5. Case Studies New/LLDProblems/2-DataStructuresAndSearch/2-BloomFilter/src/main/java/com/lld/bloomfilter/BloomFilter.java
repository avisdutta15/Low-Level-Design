package com.lld.bloomfilter;

import java.util.BitSet;

// A space-efficient probabilistic data structure for set membership testing.
//
// Properties:
//   - False positives possible: mightContain() returns true for elements never added.
//   - NO false negatives: if mightContain() returns false, the element was definitely not added.
//   - No remove: bits are never cleared (standard Bloom filter).
//   - Space: O(M) bits. Time: O(K) per add/query.
//
// Thread safety:
//   - add() is synchronized (setting K bits must be atomic).
//   - mightContain() is not synchronized (safe for probabilistic reads, higher throughput).
public class BloomFilter<T> {
    private final BitSet bitArray;
    private final int bitArraySize;      // M
    private final int numHashFunctions;  // K
    private final HashStrategy hashStrategy;
    private int insertedCount;           // N (guarded by synchronized add)

    BloomFilter(int bitArraySize, int numHashFunctions, HashStrategy hashStrategy) {
        this.bitArray = new BitSet(bitArraySize);
        this.bitArraySize = bitArraySize;
        this.numHashFunctions = numHashFunctions;
        this.hashStrategy = hashStrategy;
        this.insertedCount = 0;
    }

    // Add an element: compute K hash positions, set each bit to 1.
    // Synchronized: setting K bits must be atomic -- no partial add visible to readers.
    public synchronized void add(T element) {
        int[] positions = hashStrategy.computeHashes(element, numHashFunctions, bitArraySize);
        for (int pos : positions) {
            bitArray.set(pos);
        }
        insertedCount++;
    }

    // Query: compute K hash positions, check all bits.
    // If ALL K bits are 1 -> "probably yes" (might be false positive).
    // If ANY bit is 0 -> "definitely no" (no false negatives guaranteed).
    //
    // Not synchronized: reads are safe for a probabilistic structure.
    // Worst case: a concurrent add sets some bits mid-query -> stale "no" (safe, not harmful).
    public boolean mightContain(T element) {
        int[] positions = hashStrategy.computeHashes(element, numHashFunctions, bitArraySize);
        for (int pos : positions) {
            if (!bitArray.get(pos)) {
                return false; // definitely not in the set
            }
        }
        return true; // probably yes (all K bits are 1)
    }

    // Expected false positive rate: (1 - e^(-KN/M))^K
    // Increases as more elements are added (N grows).
    public double getExpectedFalsePositiveRate() {
        double exponent = -(double) numHashFunctions * insertedCount / bitArraySize;
        return Math.pow(1 - Math.exp(exponent), numHashFunctions);
    }

    // Fraction of bits currently set to 1.
    public double getFillRatio() {
        return (double) bitArray.cardinality() / bitArraySize;
    }

    public int getBitArraySize() { return bitArraySize; }
    public int getNumHashFunctions() { return numHashFunctions; }
    public int getInsertedCount() { return insertedCount; }
}
