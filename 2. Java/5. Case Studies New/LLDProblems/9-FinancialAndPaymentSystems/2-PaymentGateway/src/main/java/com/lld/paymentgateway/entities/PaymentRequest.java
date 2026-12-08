package com.lld.paymentgateway.entities;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

public class PaymentRequest {
    private final String orderId;                      // idempotency key
    private final double amount;
    private final String currency;
    private final PaymentType paymentType;
    private final Merchant merchant;
    private final Customer customer;
    private final Map<String, String> paymentDetails;  // card number, upiId, etc.

    public PaymentRequest(String orderId, double amount, String currency,
                          PaymentType paymentType, Merchant merchant,
                          Customer customer, Map<String, String> paymentDetails) {
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.paymentType = paymentType;
        this.merchant = merchant;
        this.customer = customer;
        this.paymentDetails = paymentDetails;
    }

    public String getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentType getPaymentType() { return paymentType; }
    public Merchant getMerchant() { return merchant; }
    public Customer getCustomer() { return customer; }
    public Map<String, String> getPaymentDetails() { return paymentDetails; }
}