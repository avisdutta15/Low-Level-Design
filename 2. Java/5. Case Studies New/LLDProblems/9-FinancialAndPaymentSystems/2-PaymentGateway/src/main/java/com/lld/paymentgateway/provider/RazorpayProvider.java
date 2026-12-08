package com.lld.paymentgateway.provider;

import com.lld.paymentgateway.entities.Transaction;

// Simulates Razorpay API calls
public class RazorpayProvider implements PaymentProvider {
    @Override
    public boolean processPayment(Transaction transaction) {
        System.out.println("  [Razorpay] Processing " + transaction.getAmount()
                + " " + transaction.getCurrency() + " for order " + transaction.getOrderId());
        return true;
    }

    @Override
    public boolean processRefund(Transaction transaction) {
        System.out.println("  [Razorpay] Refunding " + transaction.getAmount()
                + " " + transaction.getCurrency() + " for order " + transaction.getOrderId());
        return true;
    }

    @Override
    public String getName() { return "Razorpay"; }
}