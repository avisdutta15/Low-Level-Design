package com.lld.parkinglot.observer;

import com.lld.parkinglot.enums.VehicleType;

public record ParkingEvent(VehicleType vehicleType, EventType eventType) {}
