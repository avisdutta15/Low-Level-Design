package com.lld.shoppingcart.strategies;

import com.lld.shoppingcart.entities.CartItem;

import java.util.List;

public class BuyXGetYDiscount implements DiscountStrategy {
    private final String productId;
    private final int buyX;
    private final int getY;

    public BuyXGetYDiscount(String productId, int buyX, int getY) {
        this.productId = productId;
        this.buyX = buyX;
        this.getY = getY;
    }

    @Override
    public double applyDiscount(double subtotal, List<CartItem> items) {
        for (CartItem item : items) {
            if (item.getProduct().getId().equals(productId)) {
                int qty = item.getQuantity();
                int groupSize = buyX + getY;
                int freeItems = (qty / groupSize) * getY;
                double discount = freeItems * item.getProduct().getPrice();
                return subtotal - discount;
            }
        }
        return subtotal;
    }
}
