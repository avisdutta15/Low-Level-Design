package com.lld.digitalwalletservice.transaction;

import com.lld.digitalwalletservice.entities.Wallet;
import com.lld.digitalwalletservice.enums.TransactionType;
import com.lld.digitalwalletservice.funding.FundingStrategy;

// Add money from external source -> wallet.
// Uses FundingStrategy to pull money (UPI/Card/NetBanking).
public class AddMoneyTransaction extends Transaction {
    private final Wallet wallet;
    private final FundingStrategy fundingStrategy;

    public AddMoneyTransaction(String requestId, Wallet wallet, double amount,
                               FundingStrategy fundingStrategy) {
        super(requestId, TransactionType.ADD_MONEY, amount);
        this.wallet = wallet;
        this.fundingStrategy = fundingStrategy;
        setDescription("Add Rs" + (int) amount + " to " + wallet.getUserId() + " via " + fundingStrategy.getName());
    }

    @Override
    protected void validate() {
        if (getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
    }

    @Override
    protected void execute() {
        // Pull money from external source
        boolean funded = fundingStrategy.fund(getAmount());
        if (!funded) throw new RuntimeException("Funding failed via " + fundingStrategy.getName());

        // Credit wallet (synchronized on wallet for thread safety)
        synchronized (wallet) {
            wallet.credit(getAmount());
        }
    }

    public Wallet getWallet() { return wallet; }
}