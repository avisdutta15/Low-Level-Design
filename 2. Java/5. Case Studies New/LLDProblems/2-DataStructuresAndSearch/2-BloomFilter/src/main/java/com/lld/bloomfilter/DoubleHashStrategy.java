package com.lld.bloomfilter;

// Double hashing technique: hash_i = (hash1 + i * hash2) % M
// Gives K different positions from just 2 hash computations.
// Same approach used by Google Guava's BloomFilter.
public class DoubleHashStrategy implements HashStrategy {

    @Override
    public int[] computeHashes(Object element, int numHashFunctions, int bitArraySize) {
        int hash1 = element.hashCode();
        // FNV-1a inspired second hash -- spread bits differently
        int hash2 = fnv1a(element.hashCode());

        int[] positions = new int[numHashFunctions];
        for (int i = 0; i < numHashFunctions; i++) {
            // Combine and ensure non-negative
            int combined = hash1 + i * hash2;
            positions[i] = Math.floorMod(combined, bitArraySize);
        }
        return positions;
    }

    // Simple FNV-1a-style hash to produce a second independent hash value.
    private int fnv1a(int value) {
        int hash = 0x811c9dc5; // FNV offset basis
        for (int i = 0; i < 4; i++) {
            hash ^= (value >> (i * 8)) & 0xFF;
            hash *= 0x01000193; // FNV prime
        }
        return hash;
    }
}
