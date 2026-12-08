package com.lld.parkinglot.entities;

import com.lld.parkinglot.enums.VehicleType;

public abstract class Vehicle {
    private final String registrationNum;
    private final VehicleType vehicleType;

    public Vehicle(String registrationNum, VehicleType vehicleType) {
        this.registrationNum = registrationNum;
        this.vehicleType = vehicleType;
    }

    public String getRegistrationNum() { return registrationNum; }
    public VehicleType getVehicleType() { return vehicleType; }
}
