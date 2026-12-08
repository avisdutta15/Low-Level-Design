package com.lld.paymentgateway.entities;

import com.lld.paymentgateway.enums.PaymentType;
import com.lld.paymentgateway.enums.TransactionStatus;

import java.util.UUID;

public class Transaction {
    private final String transactionId;
    private final String orderId;
    private final double amount;
    private final String currency;
    private final PaymentType paymentType;
    private final Merchant merchant;
    private final Customer customer;
    private TransactionStatus status;
    private final long createdAtMs;
    private long updatedAtMs;
    private String failureReason;  // nullable

    public Transaction(String orderId, double amount, String currency,
                       PaymentType paymentType, Merchant merchant, Customer customer) {
        this.transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8);
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.paymentType = paymentType;
        this.merchant = merchant;
        this.customer = customer;
        this.status = TransactionStatus.INITIATED;
        this.createdAtMs = System.currentTimeMillis();
        this.updatedAtMs = this.createdAtMs;
    }

    public void updateStatus(TransactionStatus newStatus) {
        this.status = newStatus;
        this.updatedAtMs = System.currentTimeMillis();
    }

    public void fail(String reason) {
        this.status = TransactionStatus.FAILED;
        this.failureReason = reason;
        this.updatedAtMs = System.currentTimeMillis();
    }

    public String getTransactionId() { return transactionId; }
    public String getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentType getPaymentType() { return paymentType; }
    public Merchant getMerchant() { return merchant; }
    public Customer getCustomer() { return customer; }
    public TransactionStatus getStatus() { return status; }
    public long getCreatedAtMs() { return createdAtMs; }
    public long getUpdatedAtMs() { return updatedAtMs; }
    public String getFailureReason() { return failureReason; }
}