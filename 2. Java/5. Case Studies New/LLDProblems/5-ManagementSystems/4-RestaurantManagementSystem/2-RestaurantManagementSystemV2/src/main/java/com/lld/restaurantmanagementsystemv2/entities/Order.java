package com.lld.restaurantmanagementsystemv2.entities;

import com.lld.restaurantmanagementsystemv2.enums.OrderItemStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Order {
    private final String id;
    private final Table table;
    private final List<OrderItem> items = new ArrayList<>();

    public Order(Table table) {
        this.id = UUID.randomUUID().toString();
        this.table = table;
    }

    public void addItem(OrderItem item) { items.add(item); }

    public boolean isFullyServed() {
        return !items.isEmpty() && items.stream().allMatch(i -> i.getStatus() == OrderItemStatus.SERVED);
    }

    public double getTotal() { return items.stream().mapToDouble(OrderItem::getSubtotal).sum(); }
    public String getId() { return id; }
    public Table getTable() { return table; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
}
