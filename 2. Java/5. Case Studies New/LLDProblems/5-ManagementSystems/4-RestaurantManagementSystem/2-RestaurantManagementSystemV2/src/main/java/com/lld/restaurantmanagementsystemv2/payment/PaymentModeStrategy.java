package com.lld.restaurantmanagementsystemv2.payment;

public interface PaymentModeStrategy {
    PaymentResult pay(double amount);
}
