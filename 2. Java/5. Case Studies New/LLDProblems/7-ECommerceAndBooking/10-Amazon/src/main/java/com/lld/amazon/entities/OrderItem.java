package com.lld.amazon.entities;

public class OrderItem {
    private final Product product;
    private final int quantity;
    private final double priceAtPurchase;

    public OrderItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
        this.priceAtPurchase = product.getPrice(); // lock in current price
    }

    public double getSubtotal() { return priceAtPurchase * quantity; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public double getPriceAtPurchase() { return priceAtPurchase; }
}
