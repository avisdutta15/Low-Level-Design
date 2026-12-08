package com.lld.restaurantmanagementsystemv2.payment;

public class CardPayment implements PaymentModeStrategy {
    private final String card;

    public CardPayment(String card) { this.card = card; }

    @Override
    public PaymentResult pay(double amount) {
        System.out.println("Card ₹" + String.format("%.2f", amount) + " ending " + card.substring(12));
        return new PaymentResult(true, "Card OK");
    }
}
