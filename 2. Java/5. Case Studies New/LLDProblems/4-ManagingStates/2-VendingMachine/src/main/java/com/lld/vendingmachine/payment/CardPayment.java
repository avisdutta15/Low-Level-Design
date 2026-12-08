package com.lld.vendingmachine.payment;

import com.lld.vendingmachine.enums.PaymentStatus;
import java.util.UUID;

// Card payment -- validates card number format, simulates processing.
public class CardPayment implements PaymentModeStrategy {
    private final String cardNumber;

    public CardPayment(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    @Override
    public boolean validate() {
        return cardNumber != null && cardNumber.matches("\\d{16}");
    }

    @Override
    public PaymentResult pay(double amount) {
        return new PaymentResult(PaymentStatus.SUCCESS,
                "CARD-" + UUID.randomUUID().toString().substring(0, 8),
                "Card payment of Rs " + (int) amount + " on card ending " + cardNumber.substring(12));
    }
}