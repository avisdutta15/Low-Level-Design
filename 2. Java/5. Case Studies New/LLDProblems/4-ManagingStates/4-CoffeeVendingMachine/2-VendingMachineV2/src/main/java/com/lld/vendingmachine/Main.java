package com.lld.vendingmachine;

import com.lld.vendingmachine.chain.ChangeChainBuilder;
import com.lld.vendingmachine.chain.DenominationHandler;
import com.lld.vendingmachine.entities.*;
import com.lld.vendingmachine.enums.*;
import com.lld.vendingmachine.observer.LowStockAlert;

import java.util.Map;

/**
 * V2: State + Strategy + Observer + Decorator (add-ons) + Chain of Responsibility (change).
 */
public class Main {
    public static void main(String[] args) {
        // Setup inventory
        Inventory inventory = new Inventory(50);
        inventory.restock(Ingredient.COFFEE, 500);
        inventory.restock(Ingredient.MILK, 500);
        inventory.restock(Ingredient.WATER, 500);
        inventory.restock(Ingredient.SUGAR, 200);
        inventory.addObserver(new LowStockAlert());

        // Setup change chain: 10 notes/coins of each denomination
        DenominationHandler changeChain = ChangeChainBuilder.build(10, 10, 10, 10, 10);

        // Setup machine
        VendingMachine machine = new VendingMachine(inventory, changeChain);
        machine.addRecipe(new CoffeeRecipe(CoffeeType.ESPRESSO, "Espresso", 100,
                Map.of(Ingredient.COFFEE, 30, Ingredient.WATER, 50)));
        machine.addRecipe(new CoffeeRecipe(CoffeeType.CAPPUCCINO, "Cappuccino", 150,
                Map.of(Ingredient.COFFEE, 30, Ingredient.MILK, 100, Ingredient.WATER, 50)));
        machine.addRecipe(new CoffeeRecipe(CoffeeType.LATTE, "Latte", 130,
                Map.of(Ingredient.COFFEE, 20, Ingredient.MILK, 150, Ingredient.WATER, 30)));

        // --- Scenario 1: Plain Cappuccino (no add-ons) ---
        System.out.println("=== Scenario 1: Plain Cappuccino ===");
        machine.displayMenu();
        machine.selectCoffee(CoffeeType.CAPPUCCINO);
        machine.insertMoney(200);  // overpay by Rs 50 -- chain dispenses change

        // --- Scenario 2: Espresso with Extra Shot + Vanilla Syrup (Decorator) ---
        System.out.println("\n=== Scenario 2: Customized Espresso (Decorator) ===");
        machine.selectCoffee(CoffeeType.ESPRESSO);     // base: Rs 100
        machine.addExtraShot();                          // +Rs 30 = Rs 130
        machine.addSyrup("Vanilla");                     // +Rs 25 = Rs 155
        machine.insertMoney(200);                        // change Rs 45

        // --- Scenario 3: Latte with Milk Foam + Extra Shot ---
        System.out.println("\n=== Scenario 3: Customized Latte ===");
        machine.selectCoffee(CoffeeType.LATTE);         // base: Rs 130
        machine.addMilkFoam();                           // +Rs 20 = Rs 150
        machine.addExtraShot();                          // +Rs 30 = Rs 180
        machine.insertMoney(100);                        // Rs 80 more needed
        machine.insertMoney(100);                        // Rs 200, change Rs 20

        // --- Scenario 4: Chain runs out of a denomination ---
        System.out.println("\n=== Scenario 4: Many orders to drain change stock ===");
        for (int i = 0; i < 3; i++) {
            System.out.println("\n-- Espresso #" + (i + 1) + " --");
            machine.selectCoffee(CoffeeType.ESPRESSO);   // Rs 100
            machine.insertMoney(200);                     // change Rs 100 each time
        }

        // --- Scenario 5: Invalid operations still work ---
        System.out.println("\n=== Scenario 5: Invalid Operations ===");
        machine.insertMoney(100);    // error: select first
        machine.addExtraShot();      // error: select first

        // Final state
        System.out.println("\n=== Final Inventory ===");
        inventory.printStock();
    }
}