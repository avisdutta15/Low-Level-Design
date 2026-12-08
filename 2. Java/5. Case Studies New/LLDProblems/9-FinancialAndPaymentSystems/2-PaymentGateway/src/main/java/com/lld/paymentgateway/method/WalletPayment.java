package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

public class WalletPayment implements PaymentMethod {
    @Override
    public void validate(Map<String, String> details) {
        String walletId = details.get("walletId");
        if (walletId == null || walletId.isBlank())
            throw new IllegalArgumentException("Wallet ID is required");
    }

    @Override
    public PaymentType getType() { return PaymentType.WALLET; }
}