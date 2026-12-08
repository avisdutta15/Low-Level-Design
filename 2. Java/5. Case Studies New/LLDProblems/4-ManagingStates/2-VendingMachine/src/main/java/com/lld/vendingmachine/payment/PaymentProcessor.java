package com.lld.vendingmachine.payment;

import com.lld.vendingmachine.enums.PaymentStatus;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Same pattern as ParkingLot: idempotency -> validate() -> pay()
public class PaymentProcessor {
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();

    public PaymentResult processPayment(PaymentModeStrategy strategy, String requestId, double amount) {
        if (processedRequests.contains(requestId)) {
            return new PaymentResult(PaymentStatus.FAILED, null, "Duplicate request: " + requestId);
        }
        if (!strategy.validate()) {
            return new PaymentResult(PaymentStatus.FAILED, null, "Payment validation failed");
        }
        PaymentResult result = strategy.pay(amount);
        if (result.getStatus() == PaymentStatus.SUCCESS) {
            processedRequests.add(requestId);
        }
        return result;
    }
}