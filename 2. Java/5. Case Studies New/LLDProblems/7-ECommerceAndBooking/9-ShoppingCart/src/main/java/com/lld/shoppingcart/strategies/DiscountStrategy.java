package com.lld.shoppingcart.strategies;

import com.lld.shoppingcart.entities.CartItem;

import java.util.List;

public interface DiscountStrategy {
    double applyDiscount(double subtotal, List<CartItem> items);
}
