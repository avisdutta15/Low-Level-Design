package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.RideType;

public class RideOption {
    private final RideType type;
    private final double estimatedFare;
    private final int estimatedMinutes;
    private final boolean available; // are there drivers for this type?

    public RideOption(RideType type, double estimatedFare, int estimatedMinutes, boolean available) {
        this.type = type;
        this.estimatedFare = estimatedFare;
        this.estimatedMinutes = estimatedMinutes;
        this.available = available;
    }

    public RideType getType() { return type; }
    public double getEstimatedFare() { return estimatedFare; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public boolean isAvailable() { return available; }

    @Override
    public String toString() {
        return type + " | ₹" + String.format("%.2f", estimatedFare) +
                " | ~" + estimatedMinutes + " min" +
                (available ? "" : " (no drivers)");
    }
}
