package com.lld.ridehailingservicev2.pricing;

import com.lld.ridehailingservicev2.entities.Ride;
import com.lld.ridehailingservicev2.enums.RideType;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public class StandardPricing implements PricingStrategy {
    private final Map<RideType, double[]> rates;

    public StandardPricing() {
        rates = new HashMap<>();
        rates.put(RideType.AUTO, new double[]{30, 10, 1});
        rates.put(RideType.MINI, new double[]{50, 12, 1.5});
        rates.put(RideType.SEDAN, new double[]{80, 15, 2});
        rates.put(RideType.SUV, new double[]{120, 20, 3});
    }

    @Override
    public double calculateFare(Ride ride) {
        double[] rate = rates.get(ride.getRideType());
        if (rate == null) return 0;
        double distance = ride.getPickup().distanceTo(ride.getDrop());
        long minutes = Duration.between(ride.getStartTime(), ride.getEndTime()).toMinutes();
        if (minutes < 1) minutes = 1;
        return rate[0] + (rate[1] * distance) + (rate[2] * minutes);
    }

    // Estimate fare without a Ride object (for FareEstimate)
    public double estimateFare(RideType type, double distance, int estimatedMinutes) {
        double[] rate = rates.get(type);
        if (rate == null) return 0;
        return rate[0] + (rate[1] * distance) + (rate[2] * estimatedMinutes);
    }
}
