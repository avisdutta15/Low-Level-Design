package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.enums.CoffeeType;
import com.lld.vendingmachine.payment.PaymentProcessor;
import com.lld.vendingmachine.state.IdleState;
import com.lld.vendingmachine.state.VendingMachineState;

import java.util.LinkedHashMap;
import java.util.Map;

// V1 Orchestrator. No decorator, no chain. Simple ChangeDispenser.
public class VendingMachine {
    private final Map<CoffeeType, CoffeeRecipe> menu = new LinkedHashMap<>();
    private final Inventory inventory;
    private final PaymentProcessor paymentProcessor = new PaymentProcessor();
    private final ChangeDispenser changeDispenser = new ChangeDispenser();
    private final Object lock = new Object();  // per-machine lock for state transitions

    // Transient session state
    private VendingMachineState currentState;
    private CoffeeRecipe selectedRecipe;
    private int moneyInserted;

    public VendingMachine(Inventory inventory) {
        this.inventory = inventory;
        this.currentState = new IdleState();
    }

    public void addRecipe(CoffeeRecipe recipe) { menu.put(recipe.getType(), recipe); }

    public void displayMenu() {
        System.out.println("--- Menu ---");
        for (CoffeeRecipe recipe : menu.values()) {
            String stockStatus = inventory.hasEnough(recipe) ? "Available" : "OUT OF STOCK";
            System.out.printf("  %-15s Rs %-5d [%s]%n", recipe.getName(), recipe.getPriceRs(), stockStatus);
        }
    }

    public void selectCoffee(CoffeeType type) { synchronized (lock) { currentState.selectCoffee(this, type); } }
    public void insertMoney(int amount) { synchronized (lock) { currentState.insertMoney(this, amount); } }
    public void dispense() { synchronized (lock) { currentState.dispense(this); } }

    public Map<CoffeeType, CoffeeRecipe> getMenu() { return menu; }
    public Inventory getInventory() { return inventory; }
    public PaymentProcessor getPaymentProcessor() { return paymentProcessor; }
    public ChangeDispenser getChangeDispenser() { return changeDispenser; }

    public VendingMachineState getState() { return currentState; }
    public void setState(VendingMachineState state) { this.currentState = state; }

    public CoffeeRecipe getSelectedRecipe() { return selectedRecipe; }
    public void setSelectedRecipe(CoffeeRecipe recipe) { this.selectedRecipe = recipe; }

    public int getMoneyInserted() { return moneyInserted; }
    public void setMoneyInserted(int amount) { this.moneyInserted = amount; }
}