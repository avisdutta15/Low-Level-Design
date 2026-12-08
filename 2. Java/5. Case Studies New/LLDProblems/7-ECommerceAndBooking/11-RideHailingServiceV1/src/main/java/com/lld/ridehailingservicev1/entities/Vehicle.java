package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.RideType;

public class Vehicle {
    private final String id;
    private final RideType type;
    private final String plateNumber;

    public Vehicle(String id, RideType type, String plateNumber) {
        this.id = id;
        this.type = type;
        this.plateNumber = plateNumber;
    }

    public String getId() { return id; }
    public RideType getType() { return type; }
    public String getPlateNumber() { return plateNumber; }
}
