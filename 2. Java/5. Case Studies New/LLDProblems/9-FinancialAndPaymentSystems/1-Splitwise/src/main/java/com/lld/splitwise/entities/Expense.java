package com.lld.splitwise.entities;

import com.lld.splitwise.enums.SplitType;

import java.util.List;
import java.util.UUID;

public class Expense {
    private final String id;
    private final String description;
    private final double amount;
    private final User paidBy;
    private final List<Split> splits;
    private final SplitType splitType;

    public Expense(String description, double amount, User paidBy, List<Split> splits, SplitType splitType) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.description = description;
        this.amount = amount;
        this.paidBy = paidBy;
        this.splits = splits;
        this.splitType = splitType;
    }

    public String getId() { return id; }
    public String getDescription() { return description; }
    public double getAmount() { return amount; }
    public User getPaidBy() { return paidBy; }
    public List<Split> getSplits() { return splits; }
    public SplitType getSplitType() { return splitType; }

    @Override
    public String toString() {
        return String.format("Expense(\"%s\", $%.2f, paid by %s)", description, amount, paidBy.getName());
    }
}
