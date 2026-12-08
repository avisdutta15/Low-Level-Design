package com.lld.ridehailingservicev2.payment;

public interface PaymentModeStrategy {
    PaymentResult pay(double amount);
}
