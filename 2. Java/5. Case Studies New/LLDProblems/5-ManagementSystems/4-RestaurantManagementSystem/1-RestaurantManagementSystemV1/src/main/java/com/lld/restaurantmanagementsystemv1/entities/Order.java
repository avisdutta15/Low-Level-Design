package com.lld.restaurantmanagementsystemv1.entities;

import com.lld.restaurantmanagementsystemv1.enums.OrderStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// V1: Order has a single order-level status (the whole order transitions together).
// V2 replaces this with per-OrderItem status (each item has its own ORDERED->PREPARING->READY->SERVED).
//
// V1 limitations:
//   - Can't track which items are ready vs still cooking
//   - Chef can't mark individual items as ready
//   - Waiter can't serve partial orders (appetizer before main)
//   - All items must be ready before the order moves to READY
public class Order {
    private final String id;
    private final Table table;
    private final List<OrderItem> items = new ArrayList<>();
    private OrderStatus status;

    public Order(Table table) {
        this.id = UUID.randomUUID().toString();
        this.table = table;
        this.status = OrderStatus.PLACED;
    }

    public void addItem(MenuItem menuItem, int quantity) {
        items.add(new OrderItem(menuItem, quantity));
    }

    // V1: order-level transition. All items move together.
    // V2: each OrderItem has its own nextState() method.
    public void transition(OrderStatus expected, OrderStatus next) {
        if (this.status != expected) {
            throw new RuntimeException("Invalid transition: " + this.status + " -> " + next);
        }
        this.status = next;
    }

    public double getTotal() {
        return items.stream().mapToDouble(OrderItem::getSubtotal).sum();
    }

    public String getId() { return id; }
    public Table getTable() { return table; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
    public OrderStatus getStatus() { return status; }

    @Override
    public String toString() {
        return String.format("Order %s [%s] (Rs %.0f, %d items)",
                id.substring(0, 8), status, getTotal(), items.size());
    }

    // Simple inner value -- just menuItem + quantity. No status per item in V1.
    // V2 promotes this to a full class with its own state machine.
    public static class OrderItem {
        private final MenuItem menuItem;
        private final int quantity;

        public OrderItem(MenuItem menuItem, int quantity) {
            this.menuItem = menuItem;
            this.quantity = quantity;
        }

        public MenuItem getMenuItem() { return menuItem; }
        public int getQuantity() { return quantity; }
        public double getSubtotal() { return menuItem.getPrice() * quantity; }

        @Override
        public String toString() {
            return String.format("%s x%d (Rs %.0f)", menuItem.getName(), quantity, getSubtotal());
        }
    }
}
