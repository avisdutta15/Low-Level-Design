package com.lld.paymentgateway.provider;

import com.lld.paymentgateway.entities.Transaction;

// Adapter interface: uniform interface over different external payment APIs.
// Swap Stripe for Razorpay = change the concrete class. Zero gateway changes.
public interface PaymentProvider {
    boolean processPayment(Transaction transaction);
    boolean processRefund(Transaction transaction);
    String getName();
}