package com.lld.vendingmachine.observer;

import com.lld.vendingmachine.enums.Ingredient;

// Observer for low-stock alerts. Decouples detection from alerting.
public interface InventoryObserver {
    void onLowStock(Ingredient ingredient, int remaining, int threshold);
}