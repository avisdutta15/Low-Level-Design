package com.lld.restaurantmanagementsystemv2.entities;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Menu {
    private final Map<String, MenuItem> items = new ConcurrentHashMap<>();

    public void addItem(MenuItem item) { items.put(item.getId(), item); }
    public MenuItem getItem(String itemId) { return items.get(itemId); }
    public Map<String, MenuItem> getItems() { return Collections.unmodifiableMap(items); }
}
