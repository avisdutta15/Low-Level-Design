package com.lld.ridehailingservice.observer;

public class SMSObserver implements RideStatusObserver {
    @Override
    public void onNotification(RideNotification notification) {
        System.out.println("[SMS] " + notification.getType() + " | " + notification.getMessage());
    }
}
