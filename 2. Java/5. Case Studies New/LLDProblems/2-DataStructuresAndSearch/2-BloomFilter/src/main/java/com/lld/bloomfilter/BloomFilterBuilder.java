package com.lld.bloomfilter;

// Fluent builder that computes optimal M (bit array size) and K (hash count)
// from expected insertions N and desired false positive rate P.
//
// Formulas:
//   M = -(N * ln(P)) / (ln(2)^2)
//   K = (M / N) * ln(2)
public class BloomFilterBuilder<T> {
    private int expectedInsertions = 1000;
    private double falsePositiveRate = 0.01; // 1%
    private HashStrategy hashStrategy;

    public BloomFilterBuilder<T> expectedInsertions(int n) {
        this.expectedInsertions = n;
        return this;
    }

    public BloomFilterBuilder<T> falsePositiveRate(double p) {
        this.falsePositiveRate = p;
        return this;
    }

    public BloomFilterBuilder<T> hashStrategy(HashStrategy strategy) {
        this.hashStrategy = strategy;
        return this;
    }

    public BloomFilter<T> build() {
        // Optimal bit array size: M = -(N * ln(P)) / (ln(2)^2)
        int m = (int) Math.ceil(
                -(expectedInsertions * Math.log(falsePositiveRate)) / (Math.log(2) * Math.log(2)));

        // Optimal hash count: K = (M / N) * ln(2)
        int k = Math.max(1, (int) Math.round((double) m / expectedInsertions * Math.log(2)));

        HashStrategy strategy = hashStrategy != null ? hashStrategy : new DoubleHashStrategy();

        System.out.printf("    BloomFilter created: M=%d bits (%.1f KB), K=%d hashes, " +
                        "expected N=%d, target FP rate=%.2f%%%n",
                m, m / 8.0 / 1024, k, expectedInsertions, falsePositiveRate * 100);

        return new BloomFilter<>(m, k, strategy);
    }
}
