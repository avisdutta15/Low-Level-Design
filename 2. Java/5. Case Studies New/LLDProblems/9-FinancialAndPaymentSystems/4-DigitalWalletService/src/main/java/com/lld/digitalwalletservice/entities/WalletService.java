package com.lld.digitalwalletservice.entities;

import com.lld.digitalwalletservice.enums.TransactionStatus;
import com.lld.digitalwalletservice.funding.FundingStrategy;
import com.lld.digitalwalletservice.observer.TransactionObserver;
import com.lld.digitalwalletservice.transaction.*;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Facade: single entry point for addMoney, sendMoney, refund, miniStatement.
// Handles idempotency, creates transactions via factory-style methods,
// delegates execution to Transaction.process() (Template Method).
public class WalletService {
    private final ConcurrentHashMap<String, Wallet> wallets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Transaction> transactions = new ConcurrentHashMap<>();  // txnId -> Transaction
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();  // idempotency
    private final CopyOnWriteArrayList<TransactionObserver> observers = new CopyOnWriteArrayList<>();

    // -- Setup --

    public Wallet createWallet(String userId, double initialBalance) {
        Wallet wallet = new Wallet(userId, initialBalance);
        wallets.put(userId, wallet);
        System.out.println("  Wallet created: " + wallet);
        return wallet;
    }

    public void addObserver(TransactionObserver o) { observers.add(o); }

    // -- Add Money -----------------------------------------------------------

    public Transaction addMoney(String requestId, String userId, double amount,
                                 FundingStrategy fundingStrategy) {
        // Idempotency
        if (!processedRequests.add(requestId)) {
            System.out.println("  [Idempotency] Duplicate request: " + requestId);
            return findByRequestId(requestId);
        }

        Wallet wallet = wallets.get(userId);
        if (wallet == null) throw new IllegalArgumentException("Wallet not found: " + userId);

        AddMoneyTransaction txn = new AddMoneyTransaction(requestId, wallet, amount, fundingStrategy);
        txn.process(observers);  // Template Method: validate -> execute -> status -> notify

        // Store transaction and add to wallet history
        transactions.put(txn.getTransactionId(), txn);
        wallet.addToHistory(txn);

        System.out.println("  " + txn);
        return txn;
    }

    // -- Send Money ----------------------------------------------------------

    public Transaction sendMoney(String requestId, String senderId, String receiverId, double amount) {
        if (!processedRequests.add(requestId)) {
            System.out.println("  [Idempotency] Duplicate request: " + requestId);
            return findByRequestId(requestId);
        }

        Wallet sender = wallets.get(senderId);
        Wallet receiver = wallets.get(receiverId);
        if (sender == null) throw new IllegalArgumentException("Sender wallet not found: " + senderId);
        if (receiver == null) throw new IllegalArgumentException("Receiver wallet not found: " + receiverId);

        SendMoneyTransaction txn = new SendMoneyTransaction(requestId, sender, receiver, amount);
        txn.process(observers);

        transactions.put(txn.getTransactionId(), txn);
        sender.addToHistory(txn);
        if (!senderId.equals(receiverId)) {  // don't double-add for send-to-self (which fails anyway)
            receiver.addToHistory(txn);
        }

        System.out.println("  " + txn);
        return txn;
    }

    // -- Refund --------------------------------------------------------------

    public Transaction refund(String requestId, String originalTransactionId) {
        if (!processedRequests.add(requestId)) {
            System.out.println("  [Idempotency] Duplicate request: " + requestId);
            return findByRequestId(requestId);
        }

        Transaction original = transactions.get(originalTransactionId);
        if (original == null) throw new IllegalArgumentException("Transaction not found: " + originalTransactionId);

        RefundTransaction txn = new RefundTransaction(requestId, original);
        txn.process(observers);

        transactions.put(txn.getTransactionId(), txn);

        // Add refund to relevant wallets' history
        if (original instanceof AddMoneyTransaction addTxn) {
            addTxn.getWallet().addToHistory(txn);
        } else if (original instanceof SendMoneyTransaction sendTxn) {
            sendTxn.getSender().addToHistory(txn);
            sendTxn.getReceiver().addToHistory(txn);
        }

        System.out.println("  " + txn);
        return txn;
    }

    // -- Query ---------------------------------------------------------------

    public double getBalance(String userId) {
        Wallet wallet = wallets.get(userId);
        if (wallet == null) throw new IllegalArgumentException("Wallet not found: " + userId);
        return wallet.getBalance();
    }

    public List<Transaction> getMiniStatement(String userId, int n) {
        Wallet wallet = wallets.get(userId);
        if (wallet == null) throw new IllegalArgumentException("Wallet not found: " + userId);
        return wallet.getMiniStatement(n);
    }

    public Wallet getWallet(String userId) { return wallets.get(userId); }

    // -- Helpers -------------------------------------------------------------

    private Transaction findByRequestId(String requestId) {
        for (Transaction t : transactions.values()) {
            if (t.getRequestId().equals(requestId)) return t;
        }
        return null;
    }
}