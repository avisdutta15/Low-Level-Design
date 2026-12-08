package com.lld.restaurantmanagementsystemv2.staff;

public abstract class Staff {
    private final String id;
    private final String name;

    public Staff(String id, String name) { this.id = id; this.name = name; }
    public String getId() { return id; }
    public String getName() { return name; }
}
