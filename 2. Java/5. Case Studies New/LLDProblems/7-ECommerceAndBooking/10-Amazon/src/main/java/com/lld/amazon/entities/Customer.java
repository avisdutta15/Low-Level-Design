package com.lld.amazon.entities;

public class Customer {
    private final String id;
    private final String name;
    private final String address;
    private final Location location;
    private final ShoppingCart cart;

    public Customer(String id, String name, String address, Location location) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.location = location;
        this.cart = new ShoppingCart();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public Location getLocation() { return location; }
    public ShoppingCart getCart() { return cart; }
}
