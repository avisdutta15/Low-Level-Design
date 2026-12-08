package com.lld.splitwise.entities;

import java.util.HashMap;
import java.util.Map;

public class BalanceSheet {
    private double totalOwed;    // how much this user is owed by others
    private double totalOwing;   // how much this user owes to others
    private final Map<User, Double> balances = new HashMap<>(); // positive = they owe you, negative = you owe them

    public void updateBalance(User other, double amount) {
        balances.put(other, balances.getOrDefault(other, 0.0) + amount);
    }

    public double getTotalOwed() { return totalOwed; }
    public void setTotalOwed(double totalOwed) { this.totalOwed = totalOwed; }

    public double getTotalOwing() { return totalOwing; }
    public void setTotalOwing(double totalOwing) { this.totalOwing = totalOwing; }

    public Map<User, Double> getBalances() { return balances; }
}
