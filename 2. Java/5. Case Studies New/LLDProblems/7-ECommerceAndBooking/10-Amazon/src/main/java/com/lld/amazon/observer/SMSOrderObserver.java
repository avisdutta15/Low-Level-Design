package com.lld.amazon.observer;

public class SMSOrderObserver implements OrderObserver {
    @Override
    public void onEvent(OrderNotification n) {
        System.out.println("[SMS] Order: " + n.getOrderId() + " | " + n.getMessage());
    }
}
