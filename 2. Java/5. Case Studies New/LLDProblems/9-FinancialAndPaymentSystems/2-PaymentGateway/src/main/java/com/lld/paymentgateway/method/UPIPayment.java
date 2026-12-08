package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

public class UPIPayment implements PaymentMethod {
    @Override
    public void validate(Map<String, String> details) {
        String upiId = details.get("upiId");
        if (upiId == null || !upiId.matches(".+@.+"))
            throw new IllegalArgumentException("Invalid UPI ID: must be user@bank format");
    }

    @Override
    public PaymentType getType() { return PaymentType.UPI; }
}