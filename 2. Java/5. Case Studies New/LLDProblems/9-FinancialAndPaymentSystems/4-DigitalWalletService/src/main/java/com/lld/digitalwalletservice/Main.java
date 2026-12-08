package com.lld.digitalwalletservice;

import com.lld.digitalwalletservice.entities.*;
import com.lld.digitalwalletservice.funding.*;
import com.lld.digitalwalletservice.observer.*;
import com.lld.digitalwalletservice.transaction.*;

public class Main {
    public static void main(String[] args) {
        WalletService service = new WalletService();
        service.addObserver(new SMSNotifier());
        service.addObserver(new PushNotifier());

        // Create wallets
        service.createWallet("alice", 1000);
        service.createWallet("bob", 500);
        service.createWallet("charlie", 0);

        // --- Scenario 1: Add money via UPI ---
        System.out.println("\n=== Scenario 1: Add Money (UPI) ===");
        Transaction t1 = service.addMoney("REQ-001", "alice", 2000, new UPIFunding("alice@paytm"));
        System.out.println("  Alice balance: Rs" + (int) service.getBalance("alice"));

        // --- Scenario 2: Add money via Card ---
        System.out.println("\n=== Scenario 2: Add Money (Card) ===");
        service.addMoney("REQ-002", "bob", 1500, new CardFunding("4111111111111111"));
        System.out.println("  Bob balance: Rs" + (int) service.getBalance("bob"));

        // --- Scenario 3: Send money ---
        System.out.println("\n=== Scenario 3: Send Money ===");
        Transaction t3 = service.sendMoney("REQ-003", "alice", "bob", 500);
        System.out.println("  Alice: Rs" + (int) service.getBalance("alice"));
        System.out.println("  Bob:   Rs" + (int) service.getBalance("bob"));

        // --- Scenario 4: Send money -- insufficient balance ---
        System.out.println("\n=== Scenario 4: Insufficient Balance ===");
        service.sendMoney("REQ-004", "charlie", "alice", 100);

        // --- Scenario 5: Send to self ---
        System.out.println("\n=== Scenario 5: Send to Self ===");
        service.sendMoney("REQ-005", "alice", "alice", 100);

        // --- Scenario 6: Duplicate request (idempotency) ---
        System.out.println("\n=== Scenario 6: Duplicate Request ===");
        service.addMoney("REQ-001", "alice", 2000, new UPIFunding("alice@paytm"));
        System.out.println("  Alice balance unchanged: Rs" + (int) service.getBalance("alice"));

        // --- Scenario 7: Refund AddMoney ---
        System.out.println("\n=== Scenario 7: Refund AddMoney ===");
        service.refund("REQ-006", t1.getTransactionId());
        System.out.println("  Alice balance after refund: Rs" + (int) service.getBalance("alice"));
        System.out.println("  Original txn status: " + t1.getStatus());

        // --- Scenario 8: Refund SendMoney ---
        System.out.println("\n=== Scenario 8: Refund SendMoney ===");
        service.refund("REQ-007", t3.getTransactionId());
        System.out.println("  Alice: Rs" + (int) service.getBalance("alice"));
        System.out.println("  Bob:   Rs" + (int) service.getBalance("bob"));
        System.out.println("  Original txn status: " + t3.getStatus());

        // --- Scenario 9: Refund already reversed ---
        System.out.println("\n=== Scenario 9: Refund Already Reversed ===");
        service.refund("REQ-008", t1.getTransactionId());

        // --- Scenario 10: Mini statement ---
        System.out.println("\n=== Scenario 10: Mini Statement (Alice) ===");
        for (Transaction t : service.getMiniStatement("alice", 5)) {
            System.out.println("  " + t);
        }

        // --- Final balances ---
        System.out.println("\n=== Final Balances ===");
        System.out.println("  Alice:   Rs" + (int) service.getBalance("alice"));
        System.out.println("  Bob:     Rs" + (int) service.getBalance("bob"));
        System.out.println("  Charlie: Rs" + (int) service.getBalance("charlie"));
    }
}