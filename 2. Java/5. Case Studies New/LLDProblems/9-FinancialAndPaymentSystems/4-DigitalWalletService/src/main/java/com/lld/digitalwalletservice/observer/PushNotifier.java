package com.lld.digitalwalletservice.observer;

import com.lld.digitalwalletservice.transaction.Transaction;

public class PushNotifier implements TransactionObserver {
    @Override
    public void onTransactionComplete(Transaction transaction) {
        System.out.println("    [PUSH] " + transaction.getDescription()
                + " | Status: " + transaction.getStatus());
    }
}