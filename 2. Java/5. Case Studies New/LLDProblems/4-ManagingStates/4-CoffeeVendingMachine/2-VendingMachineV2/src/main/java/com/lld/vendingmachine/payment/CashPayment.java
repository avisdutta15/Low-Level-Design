package com.lld.vendingmachine.payment;

import java.util.UUID;

// Cash payment -- always valid, always succeeds (money already inserted)
public class CashPayment implements PaymentModeStrategy {
    @Override
    public boolean validate() { return true; }  // cash is always valid

    @Override
    public PaymentResult pay(double amount) {
        String txnId = "CASH-" + UUID.randomUUID().toString().substring(0, 8);
        return new PaymentResult(true, txnId, "Cash payment of Rs " + (int) amount);
    }
}