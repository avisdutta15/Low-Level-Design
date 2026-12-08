package com.lld.paymentgateway.observer;

import com.lld.paymentgateway.entities.Transaction;
import com.lld.paymentgateway.enums.TransactionStatus;

// Simulates HTTP callback to merchant's webhookUrl
public class MerchantNotifier implements TransactionObserver {
    @Override
    public void onStatusChange(Transaction transaction, TransactionStatus oldStatus,
                               TransactionStatus newStatus) {
        System.out.println("  [CALLBACK -> " + transaction.getMerchant().getWebhookUrl() + "] "
                + "order=" + transaction.getOrderId() + " status=" + newStatus);
    }
}