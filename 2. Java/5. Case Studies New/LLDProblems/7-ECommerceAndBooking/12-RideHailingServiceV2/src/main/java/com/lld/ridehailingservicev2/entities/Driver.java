package com.lld.ridehailingservicev2.entities;

import com.lld.ridehailingservicev2.enums.DriverStatus;
import com.lld.ridehailingservicev2.observer.RideRequest;
import com.lld.ridehailingservicev2.observer.RideRequestObserver;

import java.util.function.BiConsumer;

public class Driver implements RideRequestObserver {
    private final String id;
    private final String name;
    private final String phone;
    private volatile Location location;
    private final Vehicle vehicle;
    private DriverStatus status;
    private final Object lock = new Object();
    private double totalRating;
    private int ratingCount;

    // Callback to accept ride -- injected by RideService so driver can call back
    private BiConsumer<String, String> acceptRideCallback; // (driverId, rideId)

    // Simulated: should this driver auto-accept? (in real system, this is the driver's app UI)
    private boolean autoAccept = true;

    public Driver(String id, String name, String phone, Location location, Vehicle vehicle) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.location = location;
        this.vehicle = vehicle;
        this.status = DriverStatus.AVAILABLE;
    }

    // Injected by RideService -- driver uses this to accept
    public void setAcceptRideCallback(BiConsumer<String, String> callback) {
        this.acceptRideCallback = callback;
    }

    public void setAutoAccept(boolean autoAccept) { this.autoAccept = autoAccept; }

    // --- RideRequestObserver: system pushes ride offer ---
    @Override
    public void onRideAvailable(RideRequest request) {
        System.out.println("[Driver:" + name + "] Received ride offer: " + request.getRiderName() +
                " | " + request.getPickup() + " > " + request.getDrop() +
                " | ₹" + String.format("%.2f", request.getEstimatedFare()));

        // Driver decides -- in real system this is async (driver taps accept on phone)
        if (autoAccept && acceptRideCallback != null) {
            System.out.println("[Driver:" + name + "] Accepting ride " + request.getRideId());
            acceptRideCallback.accept(id, request.getRideId());
        } else {
            System.out.println("[Driver:" + name + "] Ignoring ride " + request.getRideId());
        }
    }

    @Override
    public void onRideTaken(String rideId) {
        System.out.println("[Driver:" + name + "] Ride " + rideId + " already taken");
    }

    // --- Status management (same as V1) ---
    public boolean tryAssign() {
        synchronized (lock) {
            if (status != DriverStatus.AVAILABLE) return false;
            status = DriverStatus.ON_RIDE;
            return true;
        }
    }

    public void release() { synchronized (lock) { status = DriverStatus.AVAILABLE; } }
    public void goOffline() { synchronized (lock) { status = DriverStatus.OFFLINE; } }
    public void goOnline() { synchronized (lock) { status = DriverStatus.AVAILABLE; } }

    public void addRating(int score) { synchronized (lock) { totalRating += score; ratingCount++; } }
    public double getAvgRating() { synchronized (lock) { return ratingCount == 0 ? 0 : totalRating / ratingCount; } }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public Vehicle getVehicle() { return vehicle; }
    public DriverStatus getStatus() { synchronized (lock) { return status; } }
}
