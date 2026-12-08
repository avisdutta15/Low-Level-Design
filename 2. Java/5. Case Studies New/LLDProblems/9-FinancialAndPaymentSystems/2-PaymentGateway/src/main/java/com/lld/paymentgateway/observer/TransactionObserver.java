package com.lld.paymentgateway.observer;

import com.lld.paymentgateway.entities.Transaction;
import com.lld.paymentgateway.enums.TransactionStatus;

public interface TransactionObserver {
    void onStatusChange(Transaction transaction, TransactionStatus oldStatus, TransactionStatus newStatus);
}