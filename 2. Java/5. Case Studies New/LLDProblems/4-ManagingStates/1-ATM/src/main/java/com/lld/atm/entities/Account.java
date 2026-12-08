package com.lld.atm.entities;

public class Account {
    private final int accountNumber;
    private int availableBalance;

    public Account(int accountNumber, int availableBalance) {
        this.accountNumber = accountNumber;
        this.availableBalance = availableBalance;
    }

    public int getAccountNumber() { return accountNumber; }
    public int getAvailableBalance() { return availableBalance; }
    public void setAvailableBalance(int balance) { this.availableBalance = balance; }
}
