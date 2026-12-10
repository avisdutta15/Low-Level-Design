package com.lld.restaurantmanagementsystemv1.entities;

// Abstract base for all staff members.
public abstract class Staff {
    private final String id;
    private final String name;

    protected Staff(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    @Override
    public String toString() { return name; }
}
