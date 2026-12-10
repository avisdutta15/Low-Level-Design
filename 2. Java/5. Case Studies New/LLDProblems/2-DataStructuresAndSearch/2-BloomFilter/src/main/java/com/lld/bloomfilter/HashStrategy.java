package com.lld.bloomfilter;

// Strategy interface for computing hash positions.
// Pluggable -- swap implementations without changing BloomFilter.
public interface HashStrategy {
    // Returns K bit positions for the given element.
    int[] computeHashes(Object element, int numHashFunctions, int bitArraySize);
}
