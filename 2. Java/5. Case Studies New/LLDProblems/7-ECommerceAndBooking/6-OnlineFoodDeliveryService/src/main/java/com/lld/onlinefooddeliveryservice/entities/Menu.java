package com.lld.onlinefooddeliveryservice.entities;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Menu {
    private final Map<String, MenuItem> items = new ConcurrentHashMap<>();

    public void addItem(MenuItem item) { items.put(item.getId(), item); }
    public MenuItem getItem(String id) { return items.get(id); }
    public Map<String, MenuItem> getItems() { return Collections.unmodifiableMap(items); }
}
