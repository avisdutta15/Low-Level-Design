package com.lld.vendingmachine.payment;

import java.util.UUID;

// Card payment -- validates card number format, simulates processing
public class CardPayment implements PaymentModeStrategy {
    private final String cardNumber;

    public CardPayment(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    @Override
    public boolean validate() {
        // Simple validation: card number must be 16 digits
        return cardNumber != null && cardNumber.matches("\\d{16}");
    }

    @Override
    public PaymentResult pay(double amount) {
        String txnId = "CARD-" + UUID.randomUUID().toString().substring(0, 8);
        return new PaymentResult(true, txnId,
                "Card payment of Rs " + (int) amount + " on card ending " + cardNumber.substring(12));
    }
}