package com.lld.ridehailingservicev2.observer;

import com.lld.ridehailingservicev2.entities.Location;
import com.lld.ridehailingservicev2.enums.RideType;

public class RideRequest {
    private final String rideId;
    private final String riderName;
    private final Location pickup;
    private final Location drop;
    private final RideType rideType;
    private final double estimatedFare;

    public RideRequest(String rideId, String riderName, Location pickup, Location drop, RideType rideType, double estimatedFare) {
        this.rideId = rideId;
        this.riderName = riderName;
        this.pickup = pickup;
        this.drop = drop;
        this.rideType = rideType;
        this.estimatedFare = estimatedFare;
    }

    public String getRideId() { return rideId; }
    public String getRiderName() { return riderName; }
    public Location getPickup() { return pickup; }
    public Location getDrop() { return drop; }
    public RideType getRideType() { return rideType; }
    public double getEstimatedFare() { return estimatedFare; }
}
