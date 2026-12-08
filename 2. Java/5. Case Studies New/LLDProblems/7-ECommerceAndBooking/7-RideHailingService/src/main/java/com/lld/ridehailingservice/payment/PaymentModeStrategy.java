package com.lld.ridehailingservice.payment;

public interface PaymentModeStrategy {
    PaymentResult pay(double amount);
}
