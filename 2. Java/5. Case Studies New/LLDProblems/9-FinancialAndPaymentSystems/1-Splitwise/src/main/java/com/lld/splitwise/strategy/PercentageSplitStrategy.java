package com.lld.splitwise.strategy;

import com.lld.splitwise.entities.Split;
import com.lld.splitwise.entities.User;

import java.util.*;

// Percentage split: each participant pays a % of the total.
// splitDetails: userId > percentage (must sum to 100).
public class PercentageSplitStrategy implements SplitStrategy {

    @Override
    public List<Split> split(double amount, User paidBy, List<User> participants, Map<String, Double> splitDetails) {
        List<Split> splits = new ArrayList<>();
        if (splitDetails == null) return splits;

        double totalPercent = 0;
        for (User participant : participants) {
            totalPercent += splitDetails.getOrDefault(participant.getId(), 0.0);
        }

        // Validate percentages sum to ~100
        if (Math.abs(totalPercent - 100) > 0.01) {
            System.out.println("    [Error] Percentages sum to " + totalPercent + ", must be 100");
            return splits;
        }

        for (User participant : participants) {
            double percent = splitDetails.getOrDefault(participant.getId(), 0.0);
            double share = Math.round(amount * percent / 100 * 100.0) / 100.0; // round to 2 decimals
            splits.add(new Split(participant, share));
        }
        return splits;
    }
}
