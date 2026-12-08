package com.lld.hotelmanagementsystem.payment;

public class CashPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult pay(double amount) {
        System.out.println("[Payment] Cash payment of ₹" + amount + " received successfully.");
        return new PaymentResult(true, "Cash payment of ₹" + amount + " completed.");
    }
}
