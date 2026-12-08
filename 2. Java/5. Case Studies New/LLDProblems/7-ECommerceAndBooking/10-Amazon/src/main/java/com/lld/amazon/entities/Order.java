package com.lld.amazon.entities;

import com.lld.amazon.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Order {
    private final String id;
    private final Customer customer;
    private final List<OrderItem> items;
    private final Warehouse warehouse;
    private volatile OrderStatus status;
    private final double total;
    private final LocalDateTime placedAt;

    public Order(Customer customer, List<OrderItem> items, Warehouse warehouse, double total) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.customer = customer;
        this.items = Collections.unmodifiableList(items);
        this.warehouse = warehouse;
        this.total = total;
        this.status = OrderStatus.PLACED;
        this.placedAt = LocalDateTime.now();
    }

    public synchronized void transition(OrderStatus expected, OrderStatus next) {
        if (this.status != expected)
            throw new RuntimeException("Invalid transition: " + status + " > " + next);
        this.status = next;
    }

    public String getId() { return id; }
    public Customer getCustomer() { return customer; }
    public List<OrderItem> getItems() { return items; }
    public Warehouse getWarehouse() { return warehouse; }
    public OrderStatus getStatus() { return status; }
    public double getTotal() { return total; }
    public LocalDateTime getPlacedAt() { return placedAt; }
}
