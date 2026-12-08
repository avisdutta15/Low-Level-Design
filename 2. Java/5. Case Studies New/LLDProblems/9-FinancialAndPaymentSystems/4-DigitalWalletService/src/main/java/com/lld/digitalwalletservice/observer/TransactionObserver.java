package com.lld.digitalwalletservice.observer;

import com.lld.digitalwalletservice.transaction.Transaction;

public interface TransactionObserver {
    void onTransactionComplete(Transaction transaction);
}