package com.lld.shoppingcart.strategies;

import com.lld.shoppingcart.entities.CartItem;

import java.util.List;

public class PercentageDiscount implements DiscountStrategy {
    private final double percentage;

    public PercentageDiscount(double percentage) { this.percentage = percentage; }

    @Override
    public double applyDiscount(double subtotal, List<CartItem> items) {
        return subtotal * (1 - percentage / 100.0);
    }
}
