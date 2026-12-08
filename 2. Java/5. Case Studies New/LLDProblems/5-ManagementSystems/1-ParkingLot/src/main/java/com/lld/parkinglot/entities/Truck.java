package com.lld.parkinglot.entities;

import com.lld.parkinglot.enums.VehicleType;

public class Truck extends Vehicle {
    public Truck(String registrationNum) {
        super(registrationNum, VehicleType.TRUCK);
    }
}
