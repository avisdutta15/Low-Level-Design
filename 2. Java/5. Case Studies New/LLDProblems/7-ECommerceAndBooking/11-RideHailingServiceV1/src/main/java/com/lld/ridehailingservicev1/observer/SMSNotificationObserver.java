package com.lld.ridehailingservicev1.observer;

public class SMSNotificationObserver implements RideObserver {
    @Override
    public void onEvent(RideEventData data) {
        System.out.println("[SMS] " + data.getEvent() + " | Ride: " + data.getRideId() +
                " | Rider: " + data.getRiderName() + " | Driver: " + data.getDriverName() +
                " | " + data.getMessage());
    }
}
