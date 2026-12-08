package com.lld.vendingmachine.entities;

import com.lld.vendingmachine.enums.Ingredient;
import com.lld.vendingmachine.observer.InventoryObserver;

import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// V1 Inventory: stock tracking + low-stock observer notifications.
public class Inventory {
    private final EnumMap<Ingredient, Integer> stock = new EnumMap<>(Ingredient.class);
    private final int lowStockThreshold;
    private final List<InventoryObserver> observers = new CopyOnWriteArrayList<>();

    public Inventory(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
        for (Ingredient i : Ingredient.values()) stock.put(i, 0);
    }

    public void addObserver(InventoryObserver observer) { observers.add(observer); }

    public void restock(Ingredient ingredient, int amount) { stock.merge(ingredient, amount, Integer::sum); }

    public boolean hasEnough(CoffeeRecipe recipe) {
        for (var entry : recipe.getIngredients().entrySet()) {
            if (stock.getOrDefault(entry.getKey(), 0) < entry.getValue()) return false;
        }
        return true;
    }

    public void deduct(CoffeeRecipe recipe) {
        for (var entry : recipe.getIngredients().entrySet()) {
            Ingredient ingredient = entry.getKey();
            int remaining = stock.get(ingredient) - entry.getValue();
            stock.put(ingredient, remaining);
            if (remaining <= lowStockThreshold) {
                for (InventoryObserver o : observers) {
                    try { o.onLowStock(ingredient, remaining, lowStockThreshold); } catch (Exception ignored) {}
                }
            }
        }
    }

    public int getStock(Ingredient ingredient) { return stock.getOrDefault(ingredient, 0); }
    public void printStock() { System.out.println("  Inventory: " + stock); }
}