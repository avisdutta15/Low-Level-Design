package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.chain.DenominationHandler;
import com.lld.vendingmachine.payment.PaymentProcessor;
import com.lld.vendingmachine.state.IdleState;
import com.lld.vendingmachine.state.VendingMachineState;

// Orchestrator. Delegates all actions to the current state.
// Holds inventory, change chain, payment processor, and session state.
public class VendingMachine {
    private final Inventory inventory;
    private final DenominationHandler changeChain;    // Chain of Responsibility for change
    private final PaymentProcessor paymentProcessor = new PaymentProcessor();
    private final Object lock = new Object();         // per-machine lock for state transitions

    // Transient session state (per-transaction)
    private VendingMachineState currentState;
    private Slot selectedSlot;    // which slot the user chose
    private int balance;          // how much money the user has inserted

    public VendingMachine(Inventory inventory, DenominationHandler changeChain) {
        this.inventory = inventory;
        this.changeChain = changeChain;
        this.currentState = new IdleState();
    }

    // -- Actions (delegated to current state) -------------------------------

    public void selectProduct(String slotId) {
        synchronized (lock) { currentState.selectProduct(this, slotId); }
    }

    public void insertMoney(int amount) {
        synchronized (lock) { currentState.insertMoney(this, amount); }
    }

    public void dispense() {
        synchronized (lock) { currentState.dispense(this); }
    }

    public void cancelTransaction() {
        synchronized (lock) { currentState.cancelTransaction(this); }
    }

    // -- Convenience --------------------------------------------------------

    public void displayInventory() { inventory.displayInventory(); }
    public void restock(String slotId, int quantity) { inventory.restock(slotId, quantity); }

    // -- Accessors for states -----------------------------------------------

    public Inventory getInventory() { return inventory; }
    public DenominationHandler getChangeChain() { return changeChain; }
    public PaymentProcessor getPaymentProcessor() { return paymentProcessor; }

    public VendingMachineState getState() { return currentState; }
    public void setState(VendingMachineState state) { this.currentState = state; }

    public Slot getSelectedSlot() { return selectedSlot; }
    public void setSelectedSlot(Slot slot) { this.selectedSlot = slot; }

    public int getBalance() { return balance; }
    public void setBalance(int balance) { this.balance = balance; }
}