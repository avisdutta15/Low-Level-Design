package com.lld.paymentgateway.provider;

import com.lld.paymentgateway.entities.Transaction;

// Simulates Stripe API calls
public class StripeProvider implements PaymentProvider {
    private boolean shouldFail = false;  // for testing retries
    private int failCount = 0;
    private int failsBeforeSuccess = 0;  // fail N times then succeed

    public StripeProvider() {}

    // Constructor for simulating transient failures
    public StripeProvider(int failsBeforeSuccess) {
        this.failsBeforeSuccess = failsBeforeSuccess;
        this.shouldFail = failsBeforeSuccess > 0;
    }

    @Override
    public boolean processPayment(Transaction transaction) {
        if (shouldFail && failCount < failsBeforeSuccess) {
            failCount++;
            throw new RuntimeException("Stripe: Connection timeout (attempt " + failCount + ")");
        }
        System.out.println("  [Stripe] Processing " + transaction.getAmount()
                + " " + transaction.getCurrency() + " for order " + transaction.getOrderId());
        return true;
    }

    @Override
    public boolean processRefund(Transaction transaction) {
        System.out.println("  [Stripe] Refunding " + transaction.getAmount()
                + " " + transaction.getCurrency() + " for order " + transaction.getOrderId());
        return true;
    }

    @Override
    public String getName() { return "Stripe"; }
}