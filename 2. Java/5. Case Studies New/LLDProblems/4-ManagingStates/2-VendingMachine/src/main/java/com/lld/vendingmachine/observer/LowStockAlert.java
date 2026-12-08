package com.lld.vendingmachine.observer;

// Concrete observer -- logs low stock to console.
public class LowStockAlert implements InventoryObserver {
    @Override
    public void onLowStock(String slotId, String productName, int remaining, int threshold) {
        System.out.printf("[LOW STOCK] %s in slot %s: %d remaining (threshold: %d)%n",
                productName, slotId, remaining, threshold);
    }
}