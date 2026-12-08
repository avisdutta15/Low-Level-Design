package com.lld.hotelmanagementsystem.payment;

public interface PaymentModeStrategy {
    PaymentResult pay(double amount);
}
