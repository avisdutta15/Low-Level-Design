package com.lld.vendingmachine.entities;

// Product is DATA -- not a subclass hierarchy.
// Adding a new product = new Product instance + addSlot(). No new classes.
public class Product {
    private final String id;                // e.g., "COKE", "CHIPS"
    private final String name;              // display name
    private final int priceRs;              // price in rupees
    private final int lowStockThreshold;    // below this -> fire low-stock alert

    public Product(String id, String name, int priceRs, int lowStockThreshold) {
        this.id = id;
        this.name = name;
        this.priceRs = priceRs;
        this.lowStockThreshold = lowStockThreshold;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getPriceRs() { return priceRs; }
    public int getLowStockThreshold() { return lowStockThreshold; }

    @Override
    public String toString() { return name + " (Rs " + priceRs + ")"; }
}