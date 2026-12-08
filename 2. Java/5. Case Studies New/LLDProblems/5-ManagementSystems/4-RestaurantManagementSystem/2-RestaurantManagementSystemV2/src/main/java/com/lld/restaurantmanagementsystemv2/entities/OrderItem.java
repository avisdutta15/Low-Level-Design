package com.lld.restaurantmanagementsystemv2.entities;

import com.lld.restaurantmanagementsystemv2.enums.OrderItemStatus;

public class OrderItem {
    private final MenuItem menuItem;
    private final int quantity;
    private OrderItemStatus status;

    public OrderItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.quantity = quantity;
        this.status = OrderItemStatus.ORDERED;
    }

    public void nextState() {
        this.status = switch (status) {
            case ORDERED -> OrderItemStatus.PREPARING;
            case PREPARING -> OrderItemStatus.READY_FOR_PICKUP;
            case READY_FOR_PICKUP -> OrderItemStatus.SERVED;
            case SERVED -> throw new RuntimeException("Already served");
        };
    }

    public double getSubtotal() { return menuItem.getPrice() * quantity; }
    public MenuItem getMenuItem() { return menuItem; }
    public int getQuantity() { return quantity; }
    public OrderItemStatus getStatus() { return status; }
}
