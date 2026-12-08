package com.lld.amazon.entities;

public class Product {
    private final String sku;
    private final String name;
    private final String description;
    private final double price;
    private final String category;
    private double rating;

    public Product(String sku, String name, String description, double price, String category, double rating) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.rating = rating;
    }

    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public String getCategory() { return category; }
    public double getRating() { return rating; }
}
