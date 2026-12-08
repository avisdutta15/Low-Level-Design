package com.lld.vendingmachine.observer;

import com.lld.vendingmachine.enums.Ingredient;

// Concrete observer -- logs low stock to console
public class LowStockAlert implements InventoryObserver {
    @Override
    public void onLowStock(Ingredient ingredient, int remaining, int threshold) {
        System.out.printf("[LOW STOCK] %s: %d remaining (threshold: %d)%n",
                ingredient, remaining, threshold);
    }
}