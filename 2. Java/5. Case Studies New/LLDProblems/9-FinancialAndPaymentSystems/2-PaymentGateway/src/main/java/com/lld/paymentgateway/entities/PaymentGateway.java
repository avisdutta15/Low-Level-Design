package com.lld.paymentgateway.entities;

import com.lld.paymentgateway.enums.TransactionStatus;
import com.lld.paymentgateway.fraud.FraudRule;
import com.lld.paymentgateway.method.PaymentMethod;
import com.lld.paymentgateway.method.PaymentMethodFactory;
import com.lld.paymentgateway.observer.TransactionObserver;
import com.lld.paymentgateway.provider.PaymentProvider;
import com.lld.paymentgateway.retry.RetryPolicy;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Facade: orchestrates the full payment pipeline.
// validate -> fraud check -> provider call (with retry) -> status update -> notify
public class PaymentGateway {
    private final TransactionRepository repository;
    private final PaymentProvider provider;
    private final FraudRule fraudChecker;         // head of fraud rule chain
    private final RetryPolicy retryPolicy;
    private final List<TransactionObserver> observers = new CopyOnWriteArrayList<>();

    public PaymentGateway(TransactionRepository repository, PaymentProvider provider,
                          FraudRule fraudChecker, RetryPolicy retryPolicy) {
        this.repository = repository;
        this.provider = provider;
        this.fraudChecker = fraudChecker;
        this.retryPolicy = retryPolicy;
    }

    public void addObserver(TransactionObserver observer) { observers.add(observer); }

    // -- Initiate Payment ---------------------------------------------------

    public PaymentResponse initiatePayment(PaymentRequest request) {
        // 1. Idempotency check
        Transaction existing = repository.findByOrderId(request.getOrderId());
        if (existing != null) {
            System.out.println("  [Idempotency] Duplicate orderId: " + request.getOrderId());
            return new PaymentResponse(existing.getTransactionId(), existing.getOrderId(),
                    existing.getStatus(), "Duplicate order -- returning existing transaction");
        }

        // 2. Create transaction
        Transaction txn = new Transaction(request.getOrderId(), request.getAmount(),
                request.getCurrency(), request.getPaymentType(),
                request.getMerchant(), request.getCustomer());
        repository.save(txn);

        // 3. Validate payment method
        try {
            PaymentMethod method = PaymentMethodFactory.create(request.getPaymentType());
            method.validate(request.getPaymentDetails());
        } catch (IllegalArgumentException e) {
            return failTransaction(txn, "Validation failed: " + e.getMessage());
        }

        // 4. Fraud check (chain of responsibility)
        String fraudResult = fraudChecker.check(txn);
        if (fraudResult != null) {
            return failTransaction(txn, fraudResult);
        }

        // 5. Status: INITIATED -> PROCESSING
        TransactionStatus oldStatus = txn.getStatus();
        txn.updateStatus(TransactionStatus.PROCESSING);
        notifyObservers(txn, oldStatus, TransactionStatus.PROCESSING);

        // 6. Call provider with retry
        try {
            boolean success = retryPolicy.execute(() -> provider.processPayment(txn));
            if (success) {
                oldStatus = txn.getStatus();
                txn.updateStatus(TransactionStatus.SUCCESS);
                notifyObservers(txn, oldStatus, TransactionStatus.SUCCESS);
                return new PaymentResponse(txn.getTransactionId(), txn.getOrderId(),
                        TransactionStatus.SUCCESS, "Payment successful via " + provider.getName());
            } else {
                return failTransaction(txn, "Provider returned failure");
            }
        } catch (RuntimeException e) {
            return failTransaction(txn, "Provider failed after retries: " + e.getMessage());
        }
    }

    // -- Initiate Refund ----------------------------------------------------

    public PaymentResponse initiateRefund(String orderId) {
        Transaction txn = repository.findByOrderId(orderId);
        if (txn == null) {
            return new PaymentResponse(null, orderId, TransactionStatus.FAILED,
                    "Transaction not found for orderId: " + orderId);
        }
        if (txn.getStatus() != TransactionStatus.SUCCESS) {
            return new PaymentResponse(txn.getTransactionId(), orderId, txn.getStatus(),
                    "Can only refund SUCCESS transactions. Current: " + txn.getStatus());
        }

        // Status: SUCCESS -> REFUND_INITIATED
        TransactionStatus oldStatus = txn.getStatus();
        txn.updateStatus(TransactionStatus.REFUND_INITIATED);
        notifyObservers(txn, oldStatus, TransactionStatus.REFUND_INITIATED);

        // Call provider refund
        boolean refunded = provider.processRefund(txn);
        if (refunded) {
            oldStatus = txn.getStatus();
            txn.updateStatus(TransactionStatus.REFUNDED);
            notifyObservers(txn, oldStatus, TransactionStatus.REFUNDED);
            return new PaymentResponse(txn.getTransactionId(), orderId,
                    TransactionStatus.REFUNDED, "Refund processed via " + provider.getName());
        } else {
            return failTransaction(txn, "Refund failed at provider");
        }
    }

    // -- Helpers ------------------------------------------------------------

    private PaymentResponse failTransaction(Transaction txn, String reason) {
        TransactionStatus oldStatus = txn.getStatus();
        txn.fail(reason);
        notifyObservers(txn, oldStatus, TransactionStatus.FAILED);
        return new PaymentResponse(txn.getTransactionId(), txn.getOrderId(),
                TransactionStatus.FAILED, reason);
    }

    private void notifyObservers(Transaction txn, TransactionStatus oldStatus,
                                  TransactionStatus newStatus) {
        for (TransactionObserver o : observers) {
            try { o.onStatusChange(txn, oldStatus, newStatus); }
            catch (Exception ignored) {}
        }
    }
}