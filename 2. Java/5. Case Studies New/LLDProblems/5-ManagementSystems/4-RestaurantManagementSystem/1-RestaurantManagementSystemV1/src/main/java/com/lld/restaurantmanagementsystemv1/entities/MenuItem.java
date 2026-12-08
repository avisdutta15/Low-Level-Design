package com.lld.restaurantmanagementsystemv1.entities;

import java.util.UUID;

public class MenuItem {
    private final String id;
    private final String name;
    private final double price;

    public MenuItem(String name, double price) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }


}
