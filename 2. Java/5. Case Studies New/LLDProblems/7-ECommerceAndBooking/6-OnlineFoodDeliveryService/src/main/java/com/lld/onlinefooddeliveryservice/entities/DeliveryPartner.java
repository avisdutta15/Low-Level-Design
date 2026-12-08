package com.lld.onlinefooddeliveryservice.entities;

import com.lld.onlinefooddeliveryservice.enums.PartnerStatus;

public class DeliveryPartner {
    private final String id;
    private final String name;
    private final String phone;
    private volatile Location location;
    private PartnerStatus status;
    private double totalRating;
    private int ratingCount;
    private final Object lock = new Object();

    public DeliveryPartner(String id, String name, String phone, Location location) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.location = location;
        this.status = PartnerStatus.AVAILABLE;
    }

    public boolean tryAssign() {
        synchronized (lock) {
            if (status != PartnerStatus.AVAILABLE) return false;
            status = PartnerStatus.ON_DELIVERY;
            return true;
        }
    }

    public void release() { synchronized (lock) { status = PartnerStatus.AVAILABLE; } }
    public void goOffline() { synchronized (lock) { status = PartnerStatus.OFFLINE; } }

    public void addRating(int score) { synchronized (lock) { totalRating += score; ratingCount++; } }
    public double getAvgRating() { synchronized (lock) { return ratingCount == 0 ? 0 : totalRating / ratingCount; } }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public PartnerStatus getStatus() { synchronized (lock) { return status; } }
}
