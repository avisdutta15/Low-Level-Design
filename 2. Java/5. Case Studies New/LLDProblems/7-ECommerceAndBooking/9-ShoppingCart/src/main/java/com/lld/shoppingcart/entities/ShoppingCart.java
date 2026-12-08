package com.lld.shoppingcart.entities;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ShoppingCart {
    private final String cartId;
    private final Customer customer;
    private final Map<String, CartItem> items = new ConcurrentHashMap<>();
    private Coupon appliedCoupon;

    public ShoppingCart(Customer customer) {
        this.cartId = UUID.randomUUID().toString().substring(0, 8);
        this.customer = customer;
    }

    public void addItem(Product product, int qty) {
        if (product == null || qty <= 0) throw new RuntimeException("Invalid product or quantity");
        CartItem existing = items.get(product.getId());
        int totalQty = (existing != null) ? existing.getQuantity() + qty : qty;

        if (!product.isAvailable(totalQty))
            throw new RuntimeException("Insufficient stock for " + product.getName() +
                    ". Available: " + product.getStock() + ", Requested: " + totalQty);

        if (existing != null) {
            existing.setQuantity(totalQty);
        } else {
            items.put(product.getId(), new CartItem(product, qty));
        }
    }

    public void removeItem(String productId) {
        CartItem removed = items.remove(productId);
        if (removed == null) throw new RuntimeException("Item not in cart: " + productId);
    }

    public void updateQuantity(String productId, int newQty) {
        CartItem item = items.get(productId);
        if (item == null) throw new RuntimeException("Item not in cart: " + productId);
        if (newQty <= 0) { items.remove(productId); return; }
        if (!item.getProduct().isAvailable(newQty))
            throw new RuntimeException("Insufficient stock for " + item.getProduct().getName());
        item.setQuantity(newQty);
    }

    public boolean applyCoupon(Coupon coupon) {
        if (coupon == null) throw new RuntimeException("Coupon cannot be null");
        double subtotal = getSubtotal();
        if (!coupon.isValid(subtotal)) return false;
        this.appliedCoupon = coupon; // replaces existing -- one at a time
        return true;
    }

    public void removeCoupon() { this.appliedCoupon = null; }

    public double getSubtotal() {
        double total = 0;
        for (CartItem item : items.values()) total += item.getSubtotal();
        return total;
    }

    public double getTotal() {
        double subtotal = getSubtotal();
        if (appliedCoupon != null && appliedCoupon.isValid(subtotal)) {
            return Math.max(0, appliedCoupon.apply(subtotal, new ArrayList<>(items.values())));
        }
        return subtotal;
    }

    public String getCartId() { return cartId; }
    public Customer getCustomer() { return customer; }
    public Map<String, CartItem> getItems() { return Collections.unmodifiableMap(items); }
    public Coupon getAppliedCoupon() { return appliedCoupon; }
}
