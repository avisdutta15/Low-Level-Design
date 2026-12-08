package com.lld.onlinefooddeliveryservice.observer;

public interface DeliveryObserver {
    void onEvent(DeliveryNotification notification);
}
