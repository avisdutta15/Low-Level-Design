package com.lld.onlinefooddeliveryservice.observer;

public class SMSDeliveryObserver implements DeliveryObserver {
    @Override
    public void onEvent(DeliveryNotification n) {
        System.out.println("[SMS] " + n.getEvent() + " | Order: " + n.getOrderId() + " | " + n.getMessage());
    }
}
