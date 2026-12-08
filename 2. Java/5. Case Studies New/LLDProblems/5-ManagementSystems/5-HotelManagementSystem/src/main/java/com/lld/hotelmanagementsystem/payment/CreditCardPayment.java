package com.lld.hotelmanagementsystem.payment;

public class CreditCardPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult pay(double amount) {
        System.out.println("[Payment] Credit Card payment of ₹" + amount + " processed successfully.");
        return new PaymentResult(true, "Credit card payment of ₹" + amount + " completed.");
    }
}
