package com.lld.vendingmachine.entities;

import java.util.LinkedHashMap;
import java.util.Map;

// V1: Greedy denomination loop for cash change. No stock tracking.
public class ChangeDispenser {
    private static final int[] DENOMINATIONS = {100, 50, 20, 10, 5};

    public Map<Integer, Integer> dispenseChange(int amount) {
        Map<Integer, Integer> change = new LinkedHashMap<>();
        int remaining = amount;
        for (int denom : DENOMINATIONS) {
            if (remaining >= denom) {
                int count = remaining / denom;
                change.put(denom, count);
                remaining %= denom;
            }
        }
        if (remaining > 0) {
            throw new RuntimeException("Cannot make exact change for Rs " + remaining);
        }
        return change;
    }
}