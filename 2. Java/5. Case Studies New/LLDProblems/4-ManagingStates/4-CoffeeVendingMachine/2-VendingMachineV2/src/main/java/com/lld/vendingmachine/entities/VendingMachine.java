package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.chain.ChangeChainBuilder;
import com.lld.vendingmachine.chain.DenominationHandler;
import com.lld.vendingmachine.decorator.*;
import com.lld.vendingmachine.enums.CoffeeType;
import com.lld.vendingmachine.enums.Ingredient;
import com.lld.vendingmachine.payment.PaymentProcessor;
import com.lld.vendingmachine.state.IdleState;
import com.lld.vendingmachine.state.VendingMachineState;

import java.util.LinkedHashMap;
import java.util.Map;

// V2 Orchestrator. Adds decorator support (customizedCoffee) and chain change.
public class VendingMachine {
    private final Map<CoffeeType, CoffeeRecipe> menu = new LinkedHashMap<>();
    private final Inventory inventory;
    private final PaymentProcessor paymentProcessor = new PaymentProcessor();
    private final DenominationHandler changeChain;    // V2: chain of responsibility for change
    private final Object lock = new Object();

    // Transient session state
    private VendingMachineState currentState;
    private CoffeeRecipe selectedRecipe;
    private Coffee customizedCoffee;    // V2: base + decorators (accumulates price/ingredients)
    private int moneyInserted;

    public VendingMachine(Inventory inventory, DenominationHandler changeChain) {
        this.inventory = inventory;
        this.changeChain = changeChain;
        this.currentState = new IdleState();
    }

    // -- Menu setup ---------------------------------------------------------

    public void addRecipe(CoffeeRecipe recipe) {
        menu.put(recipe.getType(), recipe);
    }

    public void displayMenu() {
        System.out.println("--- Menu ---");
        for (CoffeeRecipe recipe : menu.values()) {
            String stockStatus = inventory.hasEnough(recipe) ? "Available" : "OUT OF STOCK";
            System.out.printf("  %-15s Rs %-5d [%s]%n", recipe.getName(), recipe.getPriceRs(), stockStatus);
        }
        System.out.println("  Add-ons: Extra Shot (+Rs30), Milk Foam (+Rs20), Syrup (+Rs25)");
    }

    // -- Decorator add-ons (V2) ---------------------------------------------
    // Call after selectCoffee(), before insertMoney().
    // Each wraps the current customizedCoffee with a decorator.

    public void addExtraShot() {
        if (customizedCoffee == null) { System.out.println("  [Error] Select a coffee first."); return; }
        customizedCoffee = new ExtraShotDecorator(customizedCoffee);
        System.out.println("  Added Extra Shot. Total: Rs " + customizedCoffee.getPrice()
                + " (" + customizedCoffee.getDescription() + ")");
    }

    public void addMilkFoam() {
        if (customizedCoffee == null) { System.out.println("  [Error] Select a coffee first."); return; }
        customizedCoffee = new MilkFoamDecorator(customizedCoffee);
        System.out.println("  Added Milk Foam. Total: Rs " + customizedCoffee.getPrice()
                + " (" + customizedCoffee.getDescription() + ")");
    }

    public void addSyrup(String flavor) {
        if (customizedCoffee == null) { System.out.println("  [Error] Select a coffee first."); return; }
        customizedCoffee = new SyrupDecorator(customizedCoffee, flavor);
        System.out.println("  Added " + flavor + " Syrup. Total: Rs " + customizedCoffee.getPrice()
                + " (" + customizedCoffee.getDescription() + ")");
    }

    // -- Actions (delegated to current state) -------------------------------

    public void selectCoffee(CoffeeType type) {
        synchronized (lock) { currentState.selectCoffee(this, type); }
    }

    public void insertMoney(int amount) {
        synchronized (lock) { currentState.insertMoney(this, amount); }
    }

    public void dispense() {
        synchronized (lock) { currentState.dispense(this); }
    }

    // -- Accessors ----------------------------------------------------------

    public Map<CoffeeType, CoffeeRecipe> getMenu() { return menu; }
    public Inventory getInventory() { return inventory; }
    public PaymentProcessor getPaymentProcessor() { return paymentProcessor; }
    public DenominationHandler getChangeChain() { return changeChain; }

    public VendingMachineState getState() { return currentState; }
    public void setState(VendingMachineState state) { this.currentState = state; }

    public CoffeeRecipe getSelectedRecipe() { return selectedRecipe; }
    public void setSelectedRecipe(CoffeeRecipe recipe) { this.selectedRecipe = recipe; }

    public Coffee getCustomizedCoffee() { return customizedCoffee; }
    public void setCustomizedCoffee(Coffee coffee) { this.customizedCoffee = coffee; }

    public int getMoneyInserted() { return moneyInserted; }
    public void setMoneyInserted(int amount) { this.moneyInserted = amount; }
}