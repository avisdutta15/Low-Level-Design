package com.lld.parkinglot.entities;

import com.lld.parkinglot.enums.VehicleType;

public class Bike extends Vehicle {
    public Bike(String registrationNum) {
        super(registrationNum, VehicleType.BIKE);
    }
}
