package com.lld.restaurantmanagementsystemv2.staff;

import com.lld.restaurantmanagementsystemv2.entities.OrderItem;

public class Chef extends Staff {
    public Chef(String id, String name) { super(id, name); }

    public void prepareItem(OrderItem item) {
        item.nextState(); // ORDERED > PREPARING
        System.out.println("[Chef:" + getName() + "] Preparing " + item.getMenuItem().getName());
        try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        item.nextState(); // PREPARING > READY_FOR_PICKUP
        System.out.println("[Chef:" + getName() + "] " + item.getMenuItem().getName() + " ready!");
    }
}
