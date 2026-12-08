package com.lld.shoppingcart.strategies;

import com.lld.shoppingcart.entities.CartItem;

import java.util.List;

public class CategoryDiscount implements DiscountStrategy {
    private final String category;
    private final double percentage;

    public CategoryDiscount(String category, double percentage) {
        this.category = category;
        this.percentage = percentage;
    }

    @Override
    public double applyDiscount(double subtotal, List<CartItem> items) {
        double categoryTotal = 0;
        for (CartItem item : items) {
            if (item.getProduct().getCategory().equalsIgnoreCase(category)) {
                categoryTotal += item.getSubtotal();
            }
        }
        double discount = categoryTotal * (percentage / 100.0);
        return subtotal - discount;
    }
}
