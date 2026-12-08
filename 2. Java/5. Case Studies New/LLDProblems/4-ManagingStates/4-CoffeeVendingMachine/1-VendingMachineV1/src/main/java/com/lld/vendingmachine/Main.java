package com.lld.vendingmachine;

import com.lld.vendingmachine.entities.*;
import com.lld.vendingmachine.enums.*;
import com.lld.vendingmachine.observer.LowStockAlert;

import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Inventory inventory = new Inventory(50);
        inventory.restock(Ingredient.COFFEE, 200);
        inventory.restock(Ingredient.MILK, 300);
        inventory.restock(Ingredient.WATER, 500);
        inventory.restock(Ingredient.SUGAR, 100);
        inventory.addObserver(new LowStockAlert());

        VendingMachine machine = new VendingMachine(inventory);
        machine.addRecipe(new CoffeeRecipe(CoffeeType.ESPRESSO, "Espresso", 100, Map.of(Ingredient.COFFEE, 30, Ingredient.WATER, 50)));
        machine.addRecipe(new CoffeeRecipe(CoffeeType.CAPPUCCINO, "Cappuccino", 150, Map.of(Ingredient.COFFEE, 30, Ingredient.MILK, 100, Ingredient.WATER, 50)));
        machine.addRecipe(new CoffeeRecipe(CoffeeType.LATTE, "Latte", 130, Map.of(Ingredient.COFFEE, 20, Ingredient.MILK, 150, Ingredient.WATER, 30)));

        System.out.println("=== Scenario 1: Buy Cappuccino ===");
        machine.displayMenu();
        machine.selectCoffee(CoffeeType.CAPPUCCINO);
        machine.insertMoney(100);
        machine.insertMoney(100);

        System.out.println("\n=== Scenario 2: Invalid Operations ===");
        machine.insertMoney(100);
        machine.dispense();
        machine.selectCoffee(CoffeeType.ESPRESSO);
        machine.selectCoffee(CoffeeType.LATTE);
        machine.dispense();
        machine.insertMoney(100);

        System.out.println("\n=== Scenario 3: Low Stock Alert ===");
        for (int i = 0; i < 2; i++) {
            System.out.println("\n-- Latte #" + (i + 1) + " --");
            machine.selectCoffee(CoffeeType.LATTE);
            machine.insertMoney(130);
        }

        System.out.println("\n=== Final Inventory ===");
        inventory.printStock();
    }
}