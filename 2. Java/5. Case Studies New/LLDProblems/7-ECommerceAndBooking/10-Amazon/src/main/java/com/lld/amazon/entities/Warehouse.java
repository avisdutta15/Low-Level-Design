package com.lld.amazon.entities;

import java.util.concurrent.ConcurrentHashMap;

public class Warehouse {
    private final String id;
    private final String name;
    private final Location location;
    private final ConcurrentHashMap<String, StockEntry> stock = new ConcurrentHashMap<>();

    public Warehouse(String id, String name, Location location) {
        this.id = id;
        this.name = name;
        this.location = location;
    }

    public void addStock(String productId, int qty) {
        stock.computeIfAbsent(productId, k -> new StockEntry(productId)).addStock(qty);
    }

    public boolean reserveStock(String productId, int qty) {
        StockEntry entry = stock.get(productId);
        if (entry == null) return false;
        return entry.reserveStock(qty);
    }

    public void releaseStock(String productId, int qty) {
        StockEntry entry = stock.get(productId);
        if (entry != null) entry.releaseStock(qty);
    }

    public int getStock(String productId) {
        StockEntry entry = stock.get(productId);
        return entry == null ? 0 : entry.getQuantity();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Location getLocation() { return location; }
}
