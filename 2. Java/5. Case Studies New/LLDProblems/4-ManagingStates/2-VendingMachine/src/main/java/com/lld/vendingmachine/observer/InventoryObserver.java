package com.lld.vendingmachine.observer;

// Observer for low-stock alerts. Same pattern as InventoryManagement.
public interface InventoryObserver {
    void onLowStock(String slotId, String productName, int remaining, int threshold);
}