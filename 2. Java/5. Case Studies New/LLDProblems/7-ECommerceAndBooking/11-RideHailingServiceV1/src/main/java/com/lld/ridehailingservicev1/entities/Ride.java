package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.RideStatus;
import com.lld.ridehailingservicev1.enums.RideType;

import java.time.LocalDateTime;
import java.util.UUID;

public class Ride {
    private final String id;
    private final Rider rider;
    private Driver driver;
    private final Location pickup;
    private final Location drop;
    private final RideType rideType;
    private volatile RideStatus status;
    private double estimatedFare;
    private double fare;
    private final LocalDateTime requestTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int riderRating; // driver rated by rider
    private int driverRating; // rider rated by driver

    public Ride(Rider rider, Location pickup, Location drop, RideType rideType) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.rider = rider;
        this.pickup = pickup;
        this.drop = drop;
        this.rideType = rideType;
        this.status = RideStatus.REQUESTED;
        this.requestTime = LocalDateTime.now();
    }

    public void transition(RideStatus expected, RideStatus next) {
        if (this.status != expected)
            throw new RuntimeException("Invalid transition: " + status + " > " + next);
        this.status = next;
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
    public void setEstimatedFare(double estimatedFare) { this.estimatedFare = estimatedFare; }
    public double getFare() { return fare; }
    public void setFare(double fare) { this.fare = fare; }
    public LocalDateTime getRequestTime() { return requestTime; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public int getRiderRating() { return riderRating; }
    public void setRiderRating(int riderRating) { this.riderRating = riderRating; }
    public int getDriverRating() { return driverRating; }
    public void setDriverRating(int driverRating) { this.driverRating = driverRating; }
}
