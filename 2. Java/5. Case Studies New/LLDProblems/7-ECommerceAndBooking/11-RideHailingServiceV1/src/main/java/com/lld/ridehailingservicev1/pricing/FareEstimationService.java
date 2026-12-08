package com.lld.ridehailingservicev1.pricing;

import com.lld.ridehailingservicev1.entities.*;
import com.lld.ridehailingservicev1.enums.DriverStatus;
import com.lld.ridehailingservicev1.enums.RideType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class FareEstimationService {
    private static final double[][] RATES = {
            {30, 10, 1},    // AUTO
            {50, 12, 1.5},  // MINI
            {80, 15, 2},    // SEDAN
            {120, 20, 3}    // SUV
    };
    private static final double AVG_SPEED_KM_PER_MIN = 0.5;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    public FareEstimate getEstimate(Location pickup, Location drop, Collection<Driver> drivers) {
        double distance = pickup.distanceTo(drop);
        int estimatedMinutes = Math.max(1, (int) Math.ceil(distance / AVG_SPEED_KM_PER_MIN));

        List<RideOption> options = new ArrayList<>();
        RideType[] types = RideType.values();

        for (int i = 0; i < types.length; i++) {
            RideType type = types[i];
            double[] rate = RATES[i];
            double fare = rate[0] + (rate[1] * distance) + (rate[2] * estimatedMinutes);

            boolean available = false;
            for (Driver d : drivers) {
                if (d.getVehicle().getType() == type && d.getStatus() == DriverStatus.AVAILABLE) {
                    available = true;
                    break;
                }
            }
            options.add(new RideOption(type, fare, estimatedMinutes, available));
        }
        return new FareEstimate(options, pickup, drop, DEFAULT_TTL);
    }
}
