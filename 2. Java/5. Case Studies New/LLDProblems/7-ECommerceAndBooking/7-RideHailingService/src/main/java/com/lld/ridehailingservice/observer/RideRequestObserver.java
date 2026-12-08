package com.lld.ridehailingservice.observer;

// Drivers implement this to receive ride offers
public interface RideRequestObserver {
    void onRideAvailable(RideRequest request);
    void onRideTaken(String rideId);
}
