package com.lld.paymentgateway.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

// Thread-safe transaction store. Enforces idempotency by orderId.
public class TransactionRepository {
    private final ConcurrentHashMap<String, Transaction> byOrderId = new ConcurrentHashMap<>();

    // Returns null if new, existing Transaction if duplicate orderId
    public Transaction findByOrderId(String orderId) {
        return byOrderId.get(orderId);
    }

    // Returns false if orderId already exists (duplicate)
    public boolean save(Transaction transaction) {
        return byOrderId.putIfAbsent(transaction.getOrderId(), transaction) == null;
    }

    // All transactions for a merchant
    public List<Transaction> findByMerchant(String merchantId) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : byOrderId.values()) {
            if (t.getMerchant().getMerchantId().equals(merchantId)) {
                result.add(t);
            }
        }
        return result;
    }
}