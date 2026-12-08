package com.lld.amazon.entities;

import java.util.concurrent.atomic.AtomicInteger;

public class StockEntry {
    private final String productId;
    private final AtomicInteger quantity;

    public StockEntry(String productId) {
        this.productId = productId;
        this.quantity = new AtomicInteger(0);
    }

    public void addStock(int qty) { quantity.addAndGet(qty); }

    public boolean reserveStock(int qty) {
        while (true) {
            int current = quantity.get();
            if (current < qty) return false;
            if (quantity.compareAndSet(current, current - qty)) return true;
        }
    }

    public void releaseStock(int qty) { quantity.addAndGet(qty); }

    public String getProductId() { return productId; }
    public int getQuantity() { return quantity.get(); }
}
