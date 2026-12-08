package com.lld.vendingmachine.payment;

import com.lld.vendingmachine.enums.PaymentStatus;
import java.util.UUID;

// Cash payment -- money already inserted physically, always valid.
public class CashPayment implements PaymentModeStrategy {
    @Override
    public boolean validate() { return true; }

    @Override
    public PaymentResult pay(double amount) {
        return new PaymentResult(PaymentStatus.SUCCESS,
                "CASH-" + UUID.randomUUID().toString().substring(0, 8),
                "Cash payment of Rs " + (int) amount);
    }
}