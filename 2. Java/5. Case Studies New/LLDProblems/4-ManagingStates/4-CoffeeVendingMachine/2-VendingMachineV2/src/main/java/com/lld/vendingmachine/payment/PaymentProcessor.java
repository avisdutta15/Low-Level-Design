package com.lld.vendingmachine.payment;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Same pattern as ParkingLot: idempotency -> validate() -> pay()
public class PaymentProcessor {
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

    public PaymentResult processPayment(PaymentModeStrategy strategy, String requestId, double amount) {
        // Idempotency: reject duplicate requests
        if (processedRequests.contains(requestId)) {
            return new PaymentResult(false, null, "Duplicate request: " + requestId);
        }

        // Validate payment details
        if (!strategy.validate()) {
            return new PaymentResult(false, null, "Payment validation failed");
        }

        // Process
        PaymentResult result = strategy.pay(amount);

        // Track successful payments
        if (result.isSuccess()) {
            processedRequests.add(requestId);
        }
        return result;
    }
}