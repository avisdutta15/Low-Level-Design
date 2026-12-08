package com.lld.vendingmachine.state;

import com.lld.vendingmachine.entities.Slot;
import com.lld.vendingmachine.entities.VendingMachine;
import com.lld.vendingmachine.payment.CashPayment;
import com.lld.vendingmachine.payment.PaymentResult;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

// DISPENSING: CAS deduct stock, dispense product, return change via chain.
public class DispensingState implements VendingMachineState {

    @Override
    public void selectProduct(VendingMachine machine, String slotId) {
        System.out.println("  [Error] Please wait, dispensing...");
    }

    @Override
    public void insertMoney(VendingMachine machine, int amount) {
        System.out.println("  [Error] Please wait, dispensing...");
    }

    @Override
    public void dispense(VendingMachine machine) {
        Slot slot = machine.getSelectedSlot();
        int price = slot.getProduct().getPriceRs();
        int balance = machine.getBalance();

        // 1. CAS deduct stock (AtomicInteger -- same as StockEntry)
        boolean dispensed = machine.getInventory().tryDispense(slot.getSlotId());
        if (!dispensed) {
            // Race: someone bought the last one between selection and dispense
            System.out.println("  [Error] " + slot.getProduct().getName()
                    + " just went out of stock. Returning money.");
            returnMoney(machine, balance);
            resetAndIdle(machine);
            return;
        }

        System.out.println("  Dispensing " + slot.getProduct().getName() + "...");

        // 2. Process payment
        String requestId = UUID.randomUUID().toString();
        PaymentResult result = machine.getPaymentProcessor()
                .processPayment(new CashPayment(), requestId, price);
        System.out.println("  Payment: " + result.getMessage() + " [" + result.getTransactionId() + "]");

        // 3. Return change via Chain of Responsibility
        int change = balance - price;
        if (change > 0) {
            Map<Integer, Integer> coins = new LinkedHashMap<>();
            int leftover = machine.getChangeChain().dispense(change, coins);
            System.out.print("  Change Rs " + change + ": ");
            coins.forEach((denom, count) -> System.out.print(count + " x Rs" + denom + " "));
            if (leftover > 0) System.out.print("(Rs " + leftover + " could not be dispensed)");
            System.out.println();
        }

        // 4. Reset and return to idle
        resetAndIdle(machine);
        System.out.println("  Done! Ready for next customer.");
    }

    @Override
    public void cancelTransaction(VendingMachine machine) {
        System.out.println("  [Error] Please wait, dispensing...");
    }

    private void returnMoney(VendingMachine machine, int amount) {
        if (amount > 0) {
            Map<Integer, Integer> coins = new LinkedHashMap<>();
            machine.getChangeChain().dispense(amount, coins);
            System.out.print("  Returning Rs " + amount + ": ");
            coins.forEach((denom, count) -> System.out.print(count + " x Rs" + denom + " "));
            System.out.println();
        }
    }

    private void resetAndIdle(VendingMachine machine) {
        machine.setSelectedSlot(null);
        machine.setBalance(0);
        machine.setState(new IdleState());
    }
}