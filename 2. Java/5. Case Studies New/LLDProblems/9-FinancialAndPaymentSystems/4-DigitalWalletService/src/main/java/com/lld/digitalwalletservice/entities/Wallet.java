package com.lld.digitalwalletservice.entities;

import com.lld.digitalwalletservice.transaction.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Simple balance holder + transaction history.
// All balance mutations are synchronized externally (by the transaction or WalletService).
public class Wallet {
    private final String userId;
    private double balance;
    // Transaction history -- latest first. Synchronized for thread-safe append.
    private final List<Transaction> history = Collections.synchronizedList(new ArrayList<>());

    public Wallet(String userId, double initialBalance) {
        this.userId = userId;
        this.balance = initialBalance;
    }

    // Credit: add money to wallet. Always succeeds.
    public void credit(double amount) {
        balance += amount;
    }

    // Debit: subtract money. Returns false if insufficient balance.
    public boolean debit(double amount) {
        if (balance < amount) return false;
        balance -= amount;
        return true;
    }

    // Add a transaction to this wallet's history
    public void addToHistory(Transaction txn) {
        history.add(0, txn);  // insert at front = latest first
    }

    // Mini-statement: last N transactions, already sorted latest-first
    public List<Transaction> getMiniStatement(int n) {
        synchronized (history) {
            return new ArrayList<>(history.subList(0, Math.min(n, history.size())));
        }
    }

    public String getUserId() { return userId; }
    public double getBalance() { return balance; }

    @Override
    public String toString() {
        return userId + " [Rs" + String.format("%.0f", balance) + "]";
    }
}