package com.lld.digitalwalletservice.transaction;

import com.lld.digitalwalletservice.entities.Wallet;
import com.lld.digitalwalletservice.enums.TransactionStatus;
import com.lld.digitalwalletservice.enums.TransactionType;

// Reverses a previous successful transaction.
// AddMoney refund: debit the wallet.
// SendMoney refund: debit receiver, credit sender.
public class RefundTransaction extends Transaction {
    private final Transaction original;

    public RefundTransaction(String requestId, Transaction original) {
        super(requestId, TransactionType.REFUND, original.getAmount());
        this.original = original;
        setDescription("Refund of " + original.getTransactionId()
                + " (Rs" + (int) original.getAmount() + ")");
    }

    @Override
    protected void validate() {
        if (original.getStatus() != TransactionStatus.SUCCESS)
            throw new IllegalArgumentException("Can only refund SUCCESS transactions. Current: " + original.getStatus());
    }

    @Override
    protected void execute() {
        if (original instanceof AddMoneyTransaction addTxn) {
            // Reverse AddMoney: debit the wallet
            Wallet wallet = addTxn.getWallet();
            synchronized (wallet) {
                if (!wallet.debit(getAmount())) {
                    throw new RuntimeException("Insufficient balance for refund in wallet " + wallet.getUserId());
                }
            }
        } else if (original instanceof SendMoneyTransaction sendTxn) {
            // Reverse SendMoney: debit receiver, credit sender
            Wallet sender = sendTxn.getSender();
            Wallet receiver = sendTxn.getReceiver();

            // Same lock ordering as SendMoney
            Wallet first = sender.getUserId().compareTo(receiver.getUserId()) < 0 ? sender : receiver;
            Wallet second = first == sender ? receiver : sender;

            synchronized (first) {
                synchronized (second) {
                    if (!receiver.debit(getAmount())) {
                        throw new RuntimeException("Insufficient balance for refund in receiver wallet " + receiver.getUserId());
                    }
                    sender.credit(getAmount());
                }
            }
        }

        // Mark original as reversed
        original.markReversed();
    }

    public Transaction getOriginal() { return original; }
}