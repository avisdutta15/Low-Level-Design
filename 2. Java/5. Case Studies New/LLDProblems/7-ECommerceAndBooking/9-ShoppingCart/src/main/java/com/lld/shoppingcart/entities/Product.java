package com.lld.shoppingcart.entities;

import java.util.concurrent.atomic.AtomicInteger;

public class Product {
    private final String id;
    private final String name;
    private final double price;
    private final String category;
    private final AtomicInteger stock;

    public Product(String id, String name, double price, String category, int stock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.stock = new AtomicInteger(stock);
    }

    public boolean isAvailable(int qty) { return stock.get() >= qty; }

    public boolean reserveStock(int qty) {
        while (true) {
            int current = stock.get();
            if (current < qty) return false;
            if (stock.compareAndSet(current, current - qty)) return true;
        }
    }

    public void releaseStock(int qty) { stock.addAndGet(qty); }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public String getCategory() { return category; }
    public int getStock() { return stock.get(); }
}
