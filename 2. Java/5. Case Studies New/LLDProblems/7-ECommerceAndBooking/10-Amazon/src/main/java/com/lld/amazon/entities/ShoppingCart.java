package com.lld.amazon.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ShoppingCart {
    private final Map<String, CartItem> items = new ConcurrentHashMap<>();

    public void addItem(Product product, int qty) {
        CartItem existing = items.get(product.getSku());
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + qty);
        } else {
            items.put(product.getSku(), new CartItem(product, qty));
        }
    }

    public void removeItem(String productId) {
        items.remove(productId);
    }

    public double getTotal() {
        double total = 0;
        for (CartItem item : items.values()) total += item.getSubtotal();
        return total;
    }

    public List<CartItem> getItems() { return new ArrayList<>(items.values()); }
    public boolean isEmpty() { return items.isEmpty(); }
    public void clear() { items.clear(); }
}
