package com.lld.paymentgateway.fraud;

import com.lld.paymentgateway.entities.Transaction;

// Chain of Responsibility: each rule checks one thing.
// If passes, delegates to next. If fails, returns rejection reason.
// Adding new rules = new class + add to chain. Zero changes to existing rules.
public abstract class FraudRule {
    protected FraudRule next;

    public FraudRule setNext(FraudRule next) {
        this.next = next;
        return next;  // fluent chaining
    }

    // Returns null if clean, rejection reason string if fraud detected
    public abstract String check(Transaction transaction);

    // Delegate to next rule (or return null = all clean)
    protected String checkNext(Transaction transaction) {
        if (next != null) return next.check(transaction);
        return null;  // end of chain, all passed
    }
}