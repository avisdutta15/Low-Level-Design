package com.lld.ridehailingservicev2.observer;

public class SMSObserver implements RideStatusObserver {
    @Override
    public void onNotification(RideNotification notification) {
        System.out.println("[SMS] " + notification.getType() + " | " + notification.getMessage());
    }
}
