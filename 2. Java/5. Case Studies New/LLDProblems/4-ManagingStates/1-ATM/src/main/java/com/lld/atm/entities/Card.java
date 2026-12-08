package com.lld.atm.entities;

public class Card {
    private final String cardNumber;
    private final String pinNumber;
    private final Account account;

    public Card(String cardNumber, String pinNumber, Account account) {
        this.cardNumber = cardNumber;
        this.pinNumber = pinNumber;
        this.account = account;
    }

    public String getCardNumber() { return cardNumber; }
    public String getPinNumber() { return pinNumber; }
    public Account getAccount() { return account; }
}
