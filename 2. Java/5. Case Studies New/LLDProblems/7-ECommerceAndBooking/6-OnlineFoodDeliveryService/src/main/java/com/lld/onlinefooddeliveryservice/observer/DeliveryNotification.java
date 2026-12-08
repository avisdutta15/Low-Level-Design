package com.lld.onlinefooddeliveryservice.observer;

import com.lld.onlinefooddeliveryservice.enums.DeliveryEvent;

public class DeliveryNotification {
    private final DeliveryEvent event;
    private final String orderId;
    private final String message;

    public DeliveryNotification(DeliveryEvent event, String orderId, String message) {
        this.event = event;
        this.orderId = orderId;
        this.message = message;
    }

    public DeliveryEvent getEvent() { return event; }
    public String getOrderId() { return orderId; }
    public String getMessage() { return message; }
}
