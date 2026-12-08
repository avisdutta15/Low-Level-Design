package com.lld.atm.entities;

import java.time.LocalDateTime;
import java.util.UUID;

public class Transaction {
    private final String id;
    private final String atmId;
    private final int accountNumber;
    private final int amount;
    private final int balanceAfter;
    private final LocalDateTime timestamp;

    public Transaction(String atmId, int accountNumber, int amount, int balanceAfter) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.atmId = atmId;
        this.accountNumber = accountNumber;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.timestamp = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getAtmId() { return atmId; }
    public int getAccountNumber() { return accountNumber; }
    public int getAmount() { return amount; }
    public int getBalanceAfter() { return balanceAfter; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("Txn[%s] ATM=%s, Account=%d, Amount=%d, BalanceAfter=%d, Time=%s",
                id, atmId, accountNumber, amount, balanceAfter, timestamp);
    }
}
