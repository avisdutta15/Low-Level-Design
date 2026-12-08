package com.lld.inventory.strategies;

import com.lld.inventory.entities.Product;

public class FixedAmountReplenishment implements ReplenishmentStrategy {
    private final int fixedQuantity;

    public FixedAmountReplenishment(int fixedQuantity) {
        this.fixedQuantity = fixedQuantity;
    }

    @Override
    public int calculateReorderQuantity(Product product) {
        return fixedQuantity;
    }
}
