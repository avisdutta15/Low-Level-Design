package com.lld.paymentgateway.fraud;

import com.lld.paymentgateway.entities.Transaction;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Reject if customer has too many transactions in a time window.
// Thread-safe: ConcurrentHashMap for per-customer timestamp lists.
public class VelocityRule extends FraudRule {
    private final int maxTransactions;    // max allowed in window
    private final long windowMs;          // time window in milliseconds
    private final ConcurrentHashMap<String, List<Long>> customerTimestamps = new ConcurrentHashMap<>();

    public VelocityRule(int maxTransactions, long windowMs) {
        this.maxTransactions = maxTransactions;
        this.windowMs = windowMs;
    }

    @Override
    public String check(Transaction transaction) {
        String customerId = transaction.getCustomer().getCustomerId();
        long now = System.currentTimeMillis();

        // Get or create timestamp list for this customer
        List<Long> timestamps = customerTimestamps.computeIfAbsent(
                customerId, k -> new CopyOnWriteArrayList<>());

        // Remove timestamps outside the window
        long cutoff = now - windowMs;
        timestamps.removeIf(ts -> ts < cutoff);

        // Check velocity
        if (timestamps.size() >= maxTransactions) {
            return "Fraud: Customer " + customerId + " exceeded " + maxTransactions
                    + " transactions in " + (windowMs / 1000) + "s window";
        }

        // Record this transaction
        timestamps.add(now);
        return checkNext(transaction);
    }
}