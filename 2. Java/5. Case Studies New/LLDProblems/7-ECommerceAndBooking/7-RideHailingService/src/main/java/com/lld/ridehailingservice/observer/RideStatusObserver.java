package com.lld.ridehailingservice.observer;

// Rider and general observers implement this for status updates
public interface RideStatusObserver {
    void onNotification(RideNotification notification);
}
