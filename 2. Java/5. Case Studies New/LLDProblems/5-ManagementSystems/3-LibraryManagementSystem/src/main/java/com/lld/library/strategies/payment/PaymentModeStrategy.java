package com.lld.library.strategies.payment;

import com.lld.library.entities.payment.PaymentResult;

public interface PaymentModeStrategy {
    boolean validate();
    PaymentResult pay(double amount);
    PaymentResult refund(String transactionId, double amount);
}
