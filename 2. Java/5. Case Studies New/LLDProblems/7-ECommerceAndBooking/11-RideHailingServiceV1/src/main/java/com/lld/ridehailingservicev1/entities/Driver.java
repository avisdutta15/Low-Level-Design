package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.DriverStatus;

public class Driver {
    private final String id;
    private final String name;
    private final String phone;
    private volatile Location location;
    private final Vehicle vehicle;
    private DriverStatus status;
    private final Object lock = new Object();
    private double totalRating;
    private int ratingCount;

    public Driver(String id, String name, String phone, Location location, Vehicle vehicle) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.location = location;
        this.vehicle = vehicle;
        this.status = DriverStatus.AVAILABLE;
    }

    // Atomic: AVAILABLE > ON_RIDE, only one thread wins
    public boolean tryAssign() {
        synchronized (lock) {
            if (status != DriverStatus.AVAILABLE) return false;
            status = DriverStatus.ON_RIDE;
            return true;
        }
    }

    // Release: ON_RIDE > AVAILABLE
    public void release() {
        synchronized (lock) { status = DriverStatus.AVAILABLE; }
    }

    public void goOffline() {
        synchronized (lock) { status = DriverStatus.OFFLINE; }
    }

    public void goOnline() {
        synchronized (lock) { status = DriverStatus.AVAILABLE; }
    }

    public void addRating(int score) {
        synchronized (lock) {
            totalRating += score;
            ratingCount++;
        }
    }
    public double getAvgRating() {
        synchronized (lock) {
            return ratingCount == 0 ? 0 : totalRating / ratingCount;
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public Vehicle getVehicle() { return vehicle; }
    public DriverStatus getStatus() { synchronized (lock) { return status; } }
}
