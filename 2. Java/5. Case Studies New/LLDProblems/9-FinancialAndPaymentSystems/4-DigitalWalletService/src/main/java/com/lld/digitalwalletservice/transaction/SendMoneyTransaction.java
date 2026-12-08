package com.lld.digitalwalletservice.transaction;

import com.lld.digitalwalletservice.entities.Wallet;
import com.lld.digitalwalletservice.enums.TransactionType;

// Wallet-to-wallet transfer. Debits sender, credits receiver.
// Lock ordering: always lock lower userId first to prevent deadlock.
// Rollback: if credit fails after debit, reverse the debit.
public class SendMoneyTransaction extends Transaction {
    private final Wallet sender;
    private final Wallet receiver;

    public SendMoneyTransaction(String requestId, Wallet sender, Wallet receiver, double amount) {
        super(requestId, TransactionType.SEND_MONEY, amount);
        this.sender = sender;
        this.receiver = receiver;
        setDescription("Send Rs" + (int) amount + " from " + sender.getUserId() + " to " + receiver.getUserId());
    }

    @Override
    protected void validate() {
        if (getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
        if (sender.getUserId().equals(receiver.getUserId()))
            throw new IllegalArgumentException("Cannot send money to yourself");
        // Balance check inside execute (under lock) to avoid TOCTOU race
    }

    @Override
    protected void execute() {
        // Lock ordering: lower userId first to prevent deadlock
        // Thread 1: Alice -> Bob locks Alice then Bob
        // Thread 2: Bob -> Alice locks Alice then Bob (NOT Bob first!)
        Wallet first = sender.getUserId().compareTo(receiver.getUserId()) < 0 ? sender : receiver;
        Wallet second = first == sender ? receiver : sender;

        synchronized (first) {
            synchronized (second) {
                // Debit sender
                if (!sender.debit(getAmount())) {
                    throw new RuntimeException("Insufficient balance: " + sender.getUserId()
                            + " has Rs" + String.format("%.0f", sender.getBalance())
                            + ", needs Rs" + (int) getAmount());
                }

                // Credit receiver -- if this fails, rollback debit
                try {
                    receiver.credit(getAmount());
                } catch (Exception e) {
                    // Rollback: reverse the debit
                    sender.credit(getAmount());
                    throw new RuntimeException("Credit failed, debit rolled back: " + e.getMessage());
                }
            }
        }
    }

    public Wallet getSender() { return sender; }
    public Wallet getReceiver() { return receiver; }
}