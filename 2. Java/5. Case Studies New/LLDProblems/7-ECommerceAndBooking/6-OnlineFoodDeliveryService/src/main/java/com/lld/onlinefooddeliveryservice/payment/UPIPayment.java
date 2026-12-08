package com.lld.onlinefooddeliveryservice.payment;

public class UPIPayment implements PaymentModeStrategy {
    private final String upiId;
    public UPIPayment(String upiId) { this.upiId = upiId; }
    @Override
    public PaymentResult pay(double amount) {
        System.out.println("UPI ₹" + String.format("%.2f", amount) + " via " + upiId);
        return new PaymentResult(true, "UPI OK");
    }
}
