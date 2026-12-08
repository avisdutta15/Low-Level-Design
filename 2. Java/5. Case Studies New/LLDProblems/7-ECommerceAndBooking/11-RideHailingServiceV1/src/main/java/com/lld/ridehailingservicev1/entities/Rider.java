package com.lld.ridehailingservicev1.entities;

public class Rider {
    private final String id;
    private final String name;
    private final String phone;
    private double totalRating;
    private int ratingCount;
    private final Object lock = new Object();

    public Rider(String id, String name, String phone) {
        this.id = id;
        this.name = name;
        this.phone = phone;
    }

    public void addRating(int score) { synchronized (lock) { totalRating += score; ratingCount++; } }
    public double getAvgRating() { synchronized (lock) { return ratingCount == 0 ? 0 : totalRating / ratingCount; } }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
}
