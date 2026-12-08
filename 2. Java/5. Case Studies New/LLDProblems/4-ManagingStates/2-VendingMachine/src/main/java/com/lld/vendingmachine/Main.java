package com.lld.vendingmachine;

import com.lld.vendingmachine.chain.ChangeChainBuilder;
import com.lld.vendingmachine.chain.DenominationHandler;
import com.lld.vendingmachine.entities.*;
import com.lld.vendingmachine.observer.LowStockAlert;

/**
 * General-purpose Vending Machine.
 * State Pattern + Chain of Responsibility (ATM-style change) + CAS stock + Observer.
 */
public class Main {
    public static void main(String[] args) {
        // Setup inventory with products in slots
        Inventory inventory = new Inventory();
        inventory.addSlot("A1", new Product("COKE", "Coca Cola", 40, 3), 10);
        inventory.addSlot("A2", new Product("PEPSI", "Pepsi", 40, 3), 5);
        inventory.addSlot("B1", new Product("CHIPS", "Lays Chips", 30, 2), 8);
        inventory.addSlot("B2", new Product("CANDY", "Kit Kat", 25, 2), 6);
        inventory.addSlot("C1", new Product("WATER", "Water Bottle", 20, 5), 15);
        inventory.addObserver(new LowStockAlert());

        // Setup change chain: coins/notes stock per denomination
        DenominationHandler changeChain = ChangeChainBuilder.build(
                5,   // Rs 100
                10,  // Rs 50
                20,  // Rs 20
                20,  // Rs 10
                20,  // Rs 5
                20,  // Rs 2
                20   // Rs 1
        );

        VendingMachine machine = new VendingMachine(inventory, changeChain);

        // --- Scenario 1: Buy Coke, pay exact ---
        System.out.println("=== Scenario 1: Buy Coke (exact payment) ===");
        machine.displayInventory();
        machine.selectProduct("A1");
        machine.insertMoney(20);  // partial
        machine.insertMoney(20);  // exact -- auto-dispenses

        // --- Scenario 2: Buy Chips, overpay ---
        System.out.println("\n=== Scenario 2: Buy Chips (overpay, get change) ===");
        machine.selectProduct("B1");
        machine.insertMoney(50);  // overpay by Rs 20 -- change via chain

        // --- Scenario 3: Cancel transaction ---
        System.out.println("\n=== Scenario 3: Cancel mid-transaction ===");
        machine.selectProduct("C1");
        machine.insertMoney(10);  // partial
        machine.cancelTransaction();  // should return Rs 10

        // --- Scenario 4: Invalid operations ---
        System.out.println("\n=== Scenario 4: Invalid operations ===");
        machine.insertMoney(50);         // error: select first
        machine.dispense();              // error: select first
        machine.cancelTransaction();     // error: no active txn
        machine.selectProduct("A1");
        machine.selectProduct("B1");     // error: already selected
        machine.dispense();              // error: insert money first
        machine.insertMoney(40);         // exact -- dispenses

        // --- Scenario 5: Out of stock ---
        System.out.println("\n=== Scenario 5: Out of stock ===");
        // Buy all remaining Pepsi (5 cans)
        for (int i = 0; i < 5; i++) {
            machine.selectProduct("A2");
            machine.insertMoney(40);
        }
        // Try to buy one more -- should fail
        machine.selectProduct("A2");

        // --- Scenario 6: Restock ---
        System.out.println("\n=== Scenario 6: Restock ===");
        machine.restock("A2", 10);
        machine.selectProduct("A2");
        machine.insertMoney(50);

        // --- Final state ---
        System.out.println("\n=== Final Inventory ===");
        machine.displayInventory();
    }
}