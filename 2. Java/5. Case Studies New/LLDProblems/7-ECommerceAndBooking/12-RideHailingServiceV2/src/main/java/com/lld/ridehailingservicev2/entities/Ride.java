package com.lld.ridehailingservicev2.entities;

import com.lld.ridehailingservicev2.enums.RideStatus;
import com.lld.ridehailingservicev2.enums.RideType;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class Ride {
    private final String id;
    private final Rider rider;
    private Driver driver;
    private final Location pickup;
    private final Location drop;
    private final RideType rideType;
    private volatile RideStatus status;
    private final AtomicBoolean assigned = new AtomicBoolean(false);
    private double estimatedFare;
    private double fare;
    private final LocalDateTime requestTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int riderRating;
    private int driverRating;

    public Ride(Rider rider, Location pickup, Location drop, RideType rideType, double estimatedFare) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.rider = rider;
        this.pickup = pickup;
        this.drop = drop;
        this.rideType = rideType;
        this.estimatedFare = estimatedFare;
        this.status = RideStatus.REQUESTED;
        this.requestTime = LocalDateTime.now();
    }

    public void transition(RideStatus expected, RideStatus next) {
        if (this.status != expected)
            throw new RuntimeException("Invalid transition: " + status + " > " + next);
        this.status = next;
    }

    // CAS gate -- first driver to call this wins
    public boolean tryAssign(Driver driver) {
        if (assigned.compareAndSet(false, true)) {
            this.driver = driver;
            this.status = RideStatus.MATCHED;
            return true;
        }
        return false;
    }

    public String getId() { return id; }
    public Rider getRider() { return rider; }
    public Driver getDriver() { return driver; }
    public void setDriver(Driver driver) { this.driver = driver; }
    public Location getPickup() { return pickup; }
    public Location getDrop() { return drop; }
    public RideType getRideType() { return rideType; }
    public RideStatus getStatus() { return status; }
    public double getEstimatedFare() { return estimatedFare; }
    public double getFare() { return fare; }
    public void setFare(double fare) { this.fare = fare; }
    public LocalDateTime getRequestTime() { return requestTime; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime t) { this.startTime = t; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime t) { this.endTime = t; }
    public int getRiderRating() { return riderRating; }
    public void setRiderRating(int r) { this.riderRating = r; }
    public int getDriverRating() { return driverRating; }
    public void setDriverRating(int r) { this.driverRating = r; }
}
