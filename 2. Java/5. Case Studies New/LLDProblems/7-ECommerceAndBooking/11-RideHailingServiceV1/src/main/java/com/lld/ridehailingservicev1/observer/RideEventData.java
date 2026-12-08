package com.lld.ridehailingservicev1.observer;

import com.lld.ridehailingservicev1.enums.RideEvent;

public class RideEventData {
    private final RideEvent event;
    private final String rideId;
    private final String riderName;
    private final String driverName;
    private final String message;

    public RideEventData(RideEvent event, String rideId, String riderName, String driverName, String message) {
        this.event = event;
        this.rideId = rideId;
        this.riderName = riderName;
        this.driverName = driverName;
        this.message = message;
    }

    public RideEvent getEvent() { return event; }
    public String getRideId() { return rideId; }
    public String getRiderName() { return riderName; }
    public String getDriverName() { return driverName; }
    public String getMessage() { return message; }
}
