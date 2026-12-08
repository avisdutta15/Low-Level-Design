package com.lld.paymentgateway.entities;

import com.lld.paymentgateway.enums.TransactionStatus;

public class PaymentResponse {
    private final String transactionId;
    private final String orderId;
    private final TransactionStatus status;
    private final String message;

    public PaymentResponse(String transactionId, String orderId,
                           TransactionStatus status, String message) {
        this.transactionId = transactionId;
        this.orderId = orderId;
        this.status = status;
        this.message = message;
    }

    public String getTransactionId() { return transactionId; }
    public String getOrderId() { return orderId; }
    public TransactionStatus getStatus() { return status; }
    public String getMessage() { return message; }

    @Override
    public String toString() {
        return "PaymentResponse{txn=" + transactionId + ", order=" + orderId
                + ", status=" + status + ", msg=" + message + "}";
    }
}