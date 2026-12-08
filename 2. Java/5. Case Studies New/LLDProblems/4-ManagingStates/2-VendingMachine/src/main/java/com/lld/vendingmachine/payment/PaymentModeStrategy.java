package com.lld.vendingmachine.payment;

// Strategy interface for payment modes. Same as ParkingLot.
public interface PaymentModeStrategy {
    boolean validate();
    PaymentResult pay(double amount);
}