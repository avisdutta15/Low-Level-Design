package com.lld.onlinefooddeliveryservice.payment;

public class CODPayment implements PaymentModeStrategy {
    @Override
    public PaymentResult pay(double amount) {
        System.out.println("COD ₹" + String.format("%.2f", amount));
        return new PaymentResult(true, "COD OK");
    }
}
