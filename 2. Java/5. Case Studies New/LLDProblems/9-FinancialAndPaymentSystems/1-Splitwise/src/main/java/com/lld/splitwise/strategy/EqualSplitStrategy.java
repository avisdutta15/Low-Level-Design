package com.lld.splitwise.strategy;

import com.lld.splitwise.entities.Split;
import com.lld.splitwise.entities.User;

import java.util.*;

// Equal split: divide equally among all participants.
// Rounding: floor to 2 decimals, first person absorbs the remainder.
//   $100 / 3 = $33.33 each, remainder $0.01 > first person pays $33.34
public class EqualSplitStrategy implements SplitStrategy {

    @Override
    public List<Split> split(double amount, User paidBy, List<User> participants, Map<String, Double> splitDetails) {
        List<Split> splits = new ArrayList<>();
        int count = participants.size();

        double perPerson = Math.floor(amount * 100 / count) / 100; // round down to 2 decimals
        double remainder = amount - (perPerson * count);

        for (int i = 0; i < count; i++) {
            double share = perPerson;
            if (i == 0) share += remainder; // first person absorbs rounding difference
            splits.add(new Split(participants.get(i), share));
        }
        return splits;
    }
}
