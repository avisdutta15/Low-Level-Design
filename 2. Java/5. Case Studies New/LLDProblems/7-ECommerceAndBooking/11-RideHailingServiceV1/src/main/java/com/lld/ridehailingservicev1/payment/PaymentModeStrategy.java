package com.lld.ridehailingservicev1.payment;

public interface PaymentModeStrategy {
    PaymentResult pay(double amount);
}
