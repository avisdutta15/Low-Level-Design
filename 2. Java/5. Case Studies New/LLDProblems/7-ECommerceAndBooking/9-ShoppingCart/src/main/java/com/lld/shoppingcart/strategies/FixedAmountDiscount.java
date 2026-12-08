package com.lld.shoppingcart.strategies;

import com.lld.shoppingcart.entities.CartItem;

import java.util.List;

public class FixedAmountDiscount implements DiscountStrategy {
    private final double amount;

    public FixedAmountDiscount(double amount) { this.amount = amount; }

    @Override
    public double applyDiscount(double subtotal, List<CartItem> items) {
        return Math.max(0, subtotal - amount);
    }
}
