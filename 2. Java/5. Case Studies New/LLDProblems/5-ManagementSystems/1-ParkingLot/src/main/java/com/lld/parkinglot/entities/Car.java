package com.lld.parkinglot.entities;

import com.lld.parkinglot.enums.VehicleType;

public class Car extends Vehicle {
    public Car(String registrationNum) {
        super(registrationNum, VehicleType.CAR);
    }
}
