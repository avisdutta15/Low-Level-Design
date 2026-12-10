package com.lld.restaurantmanagementsystemv1.entities;

// A single item on the menu. Data object -- no subclasses.
// Adding a new dish = new MenuItem instance + menu.addItem(). Zero new classes.
public class MenuItem {
    private final String id;
    private final String name;
    private final double price;

    public MenuItem(String id, String name, double price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }

    @Override
    public String toString() { return String.format("%s (Rs %.0f)", name, price); }
}
