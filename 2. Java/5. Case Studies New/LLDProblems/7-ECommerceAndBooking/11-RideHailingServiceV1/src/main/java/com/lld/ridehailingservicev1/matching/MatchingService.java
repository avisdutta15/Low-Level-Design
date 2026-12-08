package com.lld.ridehailingservicev1.matching;

import com.lld.ridehailingservicev1.entities.Driver;
import com.lld.ridehailingservicev1.entities.Location;
import com.lld.ridehailingservicev1.enums.DriverStatus;
import com.lld.ridehailingservicev1.enums.RideType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MatchingService {
    private final MatchingStrategy strategy;

    public MatchingService(MatchingStrategy strategy) { this.strategy = strategy; }

    public Driver match(Collection<Driver> drivers, Location pickup, RideType type) {
        List<Driver> available = new ArrayList<>();
        for (Driver d : drivers) {
            if (d.getStatus() == DriverStatus.AVAILABLE && d.getVehicle().getType() == type)
                available.add(d);
        }
        if (available.isEmpty()) return null;
        return strategy.findDriver(available, pickup, type);
    }
}
