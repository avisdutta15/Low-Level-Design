package com.lld.amazon.observer;

public class OrderNotification {
    private final String orderId;
    private final String message;

    public OrderNotification(String orderId, String message) {
        this.orderId = orderId;
        this.message = message;
    }

    public String getOrderId() { return orderId; }
    public String getMessage() { return message; }
}
