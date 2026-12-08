package com.lld.digitalwalletservice.funding;

// Simulates pulling money via Card
public class CardFunding implements FundingStrategy {
    private final String cardNumber;

    public CardFunding(String cardNumber) { this.cardNumber = cardNumber; }

    @Override
    public boolean fund(double amount) {
        // Simple validation
        if (cardNumber == null || !cardNumber.matches("\\d{16}")) {
            System.out.println("    [Card] Invalid card number");
            return false;
        }
        System.out.println("    [Card] Charging Rs" + (int) amount + " on card ending " + cardNumber.substring(12));
        return true;
    }

    @Override
    public String getName() { return "Card"; }
}