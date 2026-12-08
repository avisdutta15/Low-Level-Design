package com.lld.digitalwalletservice.observer;

import com.lld.digitalwalletservice.transaction.Transaction;

public class SMSNotifier implements TransactionObserver {
    @Override
    public void onTransactionComplete(Transaction transaction) {
        System.out.println("    [SMS] " + transaction.getDescription()
                + " | Status: " + transaction.getStatus());
    }
}