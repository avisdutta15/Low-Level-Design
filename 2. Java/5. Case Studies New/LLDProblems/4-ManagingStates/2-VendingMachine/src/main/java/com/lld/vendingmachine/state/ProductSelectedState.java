package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.VendingMachine;

import java.util.LinkedHashMap;
import java.util.Map;

// PRODUCT_SELECTED: user has chosen a product, waiting for payment.
// Tracks money inserted so far. Supports cancellation (returns money).
public class ProductSelectedState implements VendingMachineState {
    private int balance = 0;  // running total for this transaction

    @Override
    public void selectProduct(VendingMachine machine, String slotId) {
        System.out.println("  [Error] Product already selected. Cancel first.");
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        balance += amount;
        int price = machine.getSelectedSlot().getProduct().getPriceRs();
        System.out.println("  Inserted Rs " + amount + " (balance: Rs " + balance + ")");

        if (balance >= price) {
            // Enough money -- transition to dispensing
            machine.setBalance(balance);
            machine.setState(new DispensingState());
            machine.dispense();  // auto-dispense
        } else {
            System.out.println("  Rs " + (price - balance) + " more needed.");
        }
    }

    @Override
    public void dispense(VendingMachine machine) {
        int remaining = machine.getSelectedSlot().getProduct().getPriceRs() - balance;
        System.out.println("  [Error] Insert money first. Rs " + remaining + " more needed.");
    }

    @Override
    public void cancelTransaction(VendingMachine machine) {
        System.out.println("  Transaction cancelled.");
        // Return inserted money via change chain
        if (balance > 0) {
            Map<Integer, Integer> coins = new LinkedHashMap<>();
            int leftover = machine.getChangeChain().dispense(balance, coins);
            System.out.print("  Returning Rs " + balance + ": ");
            coins.forEach((denom, count) -> System.out.print(count + " x Rs" + denom + " "));
            if (leftover > 0) System.out.print("(Rs " + leftover + " could not be returned)");
            System.out.println();
        }
        // Reset and go back to idle
        machine.setSelectedSlot(null);
        machine.setBalance(0);
        machine.setState(new IdleState());
    }
}