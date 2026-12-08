package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

public class NetBankingPayment implements PaymentMethod {
    @Override
    public void validate(Map<String, String> details) {
        String bankCode = details.get("bankCode");
        if (bankCode == null || bankCode.isBlank())
            throw new IllegalArgumentException("Bank code is required for net banking");
    }

    @Override
    public PaymentType getType() { return PaymentType.NET_BANKING; }
}