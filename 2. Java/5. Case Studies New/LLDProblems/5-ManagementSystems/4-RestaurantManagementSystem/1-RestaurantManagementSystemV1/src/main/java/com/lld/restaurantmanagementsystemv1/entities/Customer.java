package com.lld.restaurantmanagementsystemv1.entities;

public class Customer {
    private final String Id;
    private final String name;
    private final String contact;

    public Customer(String id, String name, String contact) {
        Id = id;
        this.name = name;
        this.contact = contact;
    }

    public String getId() {
        return Id;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

}
