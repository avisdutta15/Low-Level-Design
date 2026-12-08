package com.lld.inventory.strategies;

import com.lld.inventory.entities.Product;

public interface ReplenishmentStrategy {
    int calculateReorderQuantity(Product product);
}
