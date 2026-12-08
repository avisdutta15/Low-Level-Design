package com.lld.onlinefooddeliveryservice.entities;

public class Customer {
    private final String id;
    private final String name;
    private final String phone;
    private final String address;
    private final Location location;

    public Customer(String id, String name, String phone, String address, Location location) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.location = location;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public Location getLocation() { return location; }
}
