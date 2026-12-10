package com.lld.bloomfilter;

public class Main {
    public static void main(String[] args) {

        // -- Create filter for 10,000 elements with 1% false positive rate --
        System.out.println("=== Create Bloom Filter ===\n");
        BloomFilter<String> filter = new BloomFilterBuilder<String>()
                .expectedInsertions(10000)
                .falsePositiveRate(0.01)
                .build();

        // -- Add elements --
        System.out.println("\n=== Add Elements ===\n");
        String[] words = {"apple", "banana", "cherry", "date", "elderberry",
                "fig", "grape", "honeydew", "kiwi", "lemon"};
        for (String word : words) {
            filter.add(word);
        }
        System.out.printf("    Added %d elements%n", words.length);

        // -- Query: elements that WERE added (should all return true) --
        System.out.println("\n=== Query Added Elements (all should be true) ===\n");
        for (String word : words) {
            System.out.printf("    mightContain(\"%s\") = %s%n", word, filter.mightContain(word));
        }

        // -- Query: elements that were NOT added (should mostly return false) --
        System.out.println("\n=== Query Non-Added Elements (should mostly be false) ===\n");
        String[] notAdded = {"mango", "nectarine", "orange", "papaya", "quince"};
        for (String word : notAdded) {
            System.out.printf("    mightContain(\"%s\") = %s%n", word, filter.mightContain(word));
        }

        // -- Stats --
        System.out.println("\n=== Stats ===\n");
        System.out.printf("    Bit array size (M): %d bits%n", filter.getBitArraySize());
        System.out.printf("    Hash functions (K): %d%n", filter.getNumHashFunctions());
        System.out.printf("    Elements added (N): %d%n", filter.getInsertedCount());
        System.out.printf("    Fill ratio: %.4f (%.2f%% of bits set)%n",
                filter.getFillRatio(), filter.getFillRatio() * 100);
        System.out.printf("    Expected FP rate: %.6f (%.4f%%)%n",
                filter.getExpectedFalsePositiveRate(),
                filter.getExpectedFalsePositiveRate() * 100);

        // -- Stress test: add 10,000 elements, check FP rate on 10,000 non-members --
        System.out.println("\n=== Stress Test: 10,000 adds, 10,000 non-member queries ===\n");
        BloomFilter<String> stressFilter = new BloomFilterBuilder<String>()
                .expectedInsertions(10000)
                .falsePositiveRate(0.01)
                .build();

        for (int i = 0; i < 10000; i++) {
            stressFilter.add("element-" + i);
        }

        int falsePositives = 0;
        int totalQueries = 10000;
        for (int i = 0; i < totalQueries; i++) {
            if (stressFilter.mightContain("nonexistent-" + i)) {
                falsePositives++;
            }
        }

        System.out.printf("    Added: 10,000 elements%n");
        System.out.printf("    Queried: %d non-members%n", totalQueries);
        System.out.printf("    False positives: %d (%.2f%%)%n",
                falsePositives, (double) falsePositives / totalQueries * 100);
        System.out.printf("    Expected FP rate: %.4f%%%n",
                stressFilter.getExpectedFalsePositiveRate() * 100);
        System.out.printf("    Fill ratio: %.2f%%%n", stressFilter.getFillRatio() * 100);
    }
}
