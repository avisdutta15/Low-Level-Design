package com.lld.splitwise.entities;

public class Split {
    private final User user;
    private final double amount;

    public Split(User user, double amount) {
        this.user = user;
        this.amount = amount;
    }

    public User getUser() { return user; }
    public double getAmount() { return amount; }

    @Override
    public String toString() {
        return String.format("%s owes $%.2f", user.getName(), amount);
    }
}
