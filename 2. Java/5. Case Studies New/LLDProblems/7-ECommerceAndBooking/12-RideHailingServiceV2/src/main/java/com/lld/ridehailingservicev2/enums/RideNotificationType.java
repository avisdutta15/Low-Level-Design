package com.lld.ridehailingservicev2.enums;

public enum RideNotificationType {
    RIDE_AVAILABLE,    // pushed to candidate drivers
    DRIVER_MATCHED,    // pushed to rider
    RIDE_TAKEN,        // pushed to losing drivers
    RIDE_CANCELLED,    // timeout -- no one accepted
    DRIVER_EN_ROUTE, DRIVER_ARRIVED, RIDE_STARTED, RIDE_COMPLETED, RIDE_PAID
}
