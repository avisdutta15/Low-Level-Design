package com.lld.splitwise.strategy;

import com.lld.splitwise.entities.Split;
import com.lld.splitwise.entities.User;

import java.util.List;
import java.util.Map;

public interface SplitStrategy {
    List<Split> split(double amount, User paidBy, List<User> participants, Map<String, Double> splitDetails);
}
