package com.lld.ridehailingservicev1.payment;

public class CashPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult pay(double amount) {
        System.out.println("Cash ₹" + String.format("%.2f", amount));
        return new PaymentResult(true, "Cash OK");
    }
}
