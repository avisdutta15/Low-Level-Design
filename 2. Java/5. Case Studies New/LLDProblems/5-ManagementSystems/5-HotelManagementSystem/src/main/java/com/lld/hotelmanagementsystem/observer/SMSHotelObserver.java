package com.lld.hotelmanagementsystem.observer;

public class SMSHotelObserver implements HotelObserver {
    @Override
    public void onEvent(HotelNotification notification) {
        System.out.println("[SMS] " + notification.getType() + " | " + notification.getMessage());
    }
}
