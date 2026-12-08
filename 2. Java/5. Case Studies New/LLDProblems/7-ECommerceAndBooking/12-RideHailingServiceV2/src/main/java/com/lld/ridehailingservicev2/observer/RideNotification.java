package com.lld.ridehailingservicev2.observer;

import com.lld.ridehailingservicev2.enums.RideNotificationType;

public class RideNotification {
    private final RideNotificationType type;
    private final String rideId;
    private final String message;

    public RideNotification(RideNotificationType type, String rideId, String message) {
        this.type = type;
        this.rideId = rideId;
        this.message = message;
    }

    public RideNotificationType getType() { return type; }
    public String getRideId() { return rideId; }
    public String getMessage() { return message; }
}
