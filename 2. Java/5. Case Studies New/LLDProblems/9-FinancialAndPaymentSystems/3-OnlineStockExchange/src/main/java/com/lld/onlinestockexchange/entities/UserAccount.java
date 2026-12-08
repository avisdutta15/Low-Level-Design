package com.lld.onlinestockexchange.entities;

import java.util.HashMap;
import java.util.Map;

// Cash + portfolio with reservation support.
// Reserve on order placement, release on cancel, deduct on trade.
public class UserAccount {
    private final String userId;
    private final String name;
    private double balance;              // available cash
    private double reservedBalance;      // cash reserved for pending buys
    private final Map<String, Integer> portfolio = new HashMap<>();          // available shares
    private final Map<String, Integer> reservedPortfolio = new HashMap<>();  // shares reserved for pending sells

    public UserAccount(String userId, String name, double initialBalance) {
        this.userId = userId;
        this.name = name;
        this.balance = initialBalance;
    }

    // -- Cash operations (synchronized externally by StockExchange) --

    public boolean reserveFunds(double amount) {
        if (balance < amount) return false;
        balance -= amount;
        reservedBalance += amount;
        return true;
    }

    public void releaseFunds(double amount) {
        reservedBalance -= amount;
        balance += amount;
    }

    public void deductReservedFunds(double amount) {
        reservedBalance -= amount;
    }

    public void addFunds(double amount) {
        balance += amount;
    }

    // -- Share operations --

    public boolean reserveShares(String symbol, int qty) {
        int available = portfolio.getOrDefault(symbol, 0);
        if (available < qty) return false;
        portfolio.put(symbol, available - qty);
        reservedPortfolio.merge(symbol, qty, Integer::sum);
        return true;
    }

    public void releaseShares(String symbol, int qty) {
        reservedPortfolio.merge(symbol, -qty, Integer::sum);
        portfolio.merge(symbol, qty, Integer::sum);
    }

    public void deductReservedShares(String symbol, int qty) {
        reservedPortfolio.merge(symbol, -qty, Integer::sum);
    }

    public void addShares(String symbol, int qty) {
        portfolio.merge(symbol, qty, Integer::sum);
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public double getBalance() { return balance; }
    public double getReservedBalance() { return reservedBalance; }
    public Map<String, Integer> getPortfolio() { return portfolio; }

    @Override
    public String toString() {
        return name + " [balance=Rs" + String.format("%.0f", balance)
                + " reserved=Rs" + String.format("%.0f", reservedBalance)
                + " portfolio=" + portfolio + "]";
    }
}