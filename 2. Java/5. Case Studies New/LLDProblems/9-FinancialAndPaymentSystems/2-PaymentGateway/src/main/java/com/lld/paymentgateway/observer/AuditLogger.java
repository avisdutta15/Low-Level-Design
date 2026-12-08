package com.lld.paymentgateway.observer;

import com.lld.paymentgateway.entities.Transaction;
import com.lld.paymentgateway.enums.TransactionStatus;

// Logs every status transition for compliance/reconciliation
public class AuditLogger implements TransactionObserver {
    @Override
    public void onStatusChange(Transaction transaction, TransactionStatus oldStatus,
                               TransactionStatus newStatus) {
        System.out.println("  [AUDIT] " + transaction.getTransactionId()
                + " | " + transaction.getOrderId()
                + " | " + oldStatus + " -> " + newStatus
                + (transaction.getFailureReason() != null ? " | reason=" + transaction.getFailureReason() : ""));
    }
}