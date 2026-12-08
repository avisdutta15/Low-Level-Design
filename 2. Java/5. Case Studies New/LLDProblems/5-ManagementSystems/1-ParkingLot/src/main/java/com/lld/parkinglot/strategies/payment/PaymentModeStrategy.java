package com.lld.parkinglot.strategies.payment;

import com.lld.parkinglot.entities.payment.PaymentResult;

public interface PaymentModeStrategy {
    boolean validate();
    PaymentResult pay(double amount);
    PaymentResult refund(String transactionId, double amount);
}
