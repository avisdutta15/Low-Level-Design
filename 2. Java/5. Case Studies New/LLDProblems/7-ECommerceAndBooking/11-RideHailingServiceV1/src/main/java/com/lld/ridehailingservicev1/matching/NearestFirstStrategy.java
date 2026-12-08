package com.lld.ridehailingservicev1.matching;

import com.lld.ridehailingservicev1.entities.Driver;
import com.lld.ridehailingservicev1.entities.Location;
import com.lld.ridehailingservicev1.enums.DriverStatus;
import com.lld.ridehailingservicev1.enums.RideType;

import java.util.List;

public class NearestFirstStrategy implements MatchingStrategy {
    @Override
    public Driver findDriver(List<Driver> available, Location pickup, RideType type) {
        Driver nearest = null;
        double minDist = Double.MAX_VALUE;
        for (Driver d : available) {
            if (d.getVehicle().getType() != type) continue;
            if (d.getStatus() != DriverStatus.AVAILABLE) continue;
            double dist = d.getLocation().distanceTo(pickup);
            if (dist < minDist) {
                minDist = dist;
                nearest = d;
            }
        }
        return nearest;
    }
}
