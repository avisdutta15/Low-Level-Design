package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;
import java.util.Map;

// Strategy interface: each payment method validates its own details.
public interface PaymentMethod {
    void validate(Map<String, String> paymentDetails);  // throws if invalid
    PaymentType getType();
}