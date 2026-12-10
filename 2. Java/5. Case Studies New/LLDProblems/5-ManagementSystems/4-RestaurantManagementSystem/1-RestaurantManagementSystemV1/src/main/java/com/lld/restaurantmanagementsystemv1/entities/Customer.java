package com.lld.restaurantmanagementsystemv1.entities;

import java.util.UUID;

public class Customer {
    private final String id;
    private final String name;
    private final String phone;

    public Customer(String name, String phone) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.phone = phone;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }

    @Override
    public String toString() { return name; }
}
