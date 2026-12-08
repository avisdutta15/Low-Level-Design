package com.lld.paymentgateway.fraud;

import com.lld.paymentgateway.entities.Transaction;

// Reject if amount exceeds configurable limit
public class AmountLimitRule extends FraudRule {
    private final double maxAmount;

    public AmountLimitRule(double maxAmount) {
        this.maxAmount = maxAmount;
    }

    @Override
    public String check(Transaction transaction) {
        if (transaction.getAmount() > maxAmount) {
            return "Fraud: Amount " + transaction.getAmount() + " exceeds limit " + maxAmount;
        }
        return checkNext(transaction);  // pass to next rule
    }
}