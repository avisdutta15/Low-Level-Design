package com.lld.restaurantmanagementsystemv2.observer;

import com.lld.restaurantmanagementsystemv2.entities.OrderItem;
import com.lld.restaurantmanagementsystemv2.enums.RestaurantEvent;

public class RestaurantEventData {
    private final RestaurantEvent event;
    private final String message;
    private final OrderItem readyItem;

    public RestaurantEventData(RestaurantEvent event, String message, OrderItem readyItem) {
        this.event = event;
        this.message = message;
        this.readyItem = readyItem;
    }

    public RestaurantEventData(RestaurantEvent event, String message) {
        this(event, message, null);
    }

    public RestaurantEvent getEvent() { return event; }
    public String getMessage() { return message; }
    public OrderItem getReadyItem() { return readyItem; }
}
