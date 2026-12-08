package com.lld.onlinefooddeliveryservice.entities;

import com.lld.onlinefooddeliveryservice.enums.RestaurantStatus;

public class Restaurant {
    private final String id;
    private final String name;
    private final Location location;
    private final Menu menu;
    private RestaurantStatus status;
    private double totalRating;
    private int ratingCount;
    private final Object lock = new Object();

    public Restaurant(String id, String name, Location location) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.menu = new Menu();
        this.status = RestaurantStatus.OPEN;
    }

    public void addRating(int score) { synchronized (lock) { totalRating += score; ratingCount++; } }
    public double getAvgRating() { synchronized (lock) { return ratingCount == 0 ? 0 : totalRating / ratingCount; } }

    public String getId() { return id; }
    public String getName() { return name; }
    public Location getLocation() { return location; }
    public Menu getMenu() { return menu; }
    public RestaurantStatus getStatus() { return status; }
    public void setStatus(RestaurantStatus status) { this.status = status; }
}
