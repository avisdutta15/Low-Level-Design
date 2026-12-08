package com.lld.paymentgateway.method;

import com.lld.paymentgateway.enums.PaymentType;

// Factory: creates the right PaymentMethod based on PaymentType.
// Adding a new type = new class + one case here. Open/Closed for methods.
public class PaymentMethodFactory {
    public static PaymentMethod create(PaymentType type) {
        return switch (type) {
            case CARD -> new CardPayment();
            case UPI -> new UPIPayment();
            case NET_BANKING -> new NetBankingPayment();
            case WALLET -> new WalletPayment();
        };
    }
}