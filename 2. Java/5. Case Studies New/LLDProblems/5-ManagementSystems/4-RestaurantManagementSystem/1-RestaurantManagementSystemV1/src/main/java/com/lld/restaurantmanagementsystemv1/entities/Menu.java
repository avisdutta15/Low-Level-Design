package com.lld.restaurantmanagementsystemv1.entities;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Flat map of menu items. No sections in V1 (keeps it simple).
public class Menu {
    private final Map<String, MenuItem> items = new LinkedHashMap<>();

    public void addItem(MenuItem item) { items.put(item.getId(), item); }
    public MenuItem getItem(String itemId) { return items.get(itemId); }
    public Map<String, MenuItem> getItems() { return Collections.unmodifiableMap(items); }

    public void display() {
        System.out.println("    --- Menu ---");
        for (MenuItem item : items.values()) {
            System.out.println("      " + item);
        }
    }
}
