package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

public class CardPayment implements PaymentMethod {
    @Override
    public void validate(Map<String, String> details) {
        String cardNumber = details.get("cardNumber");
        String expiry = details.get("expiry");
        if (cardNumber == null || !cardNumber.matches("\\d{16}"))
            throw new IllegalArgumentException("Invalid card number: must be 16 digits");
        if (expiry == null || !expiry.matches("\\d{2}/\\d{2}"))
            throw new IllegalArgumentException("Invalid expiry: must be MM/YY");
    }

    @Override
    public PaymentType getType() { return PaymentType.CARD; }
}