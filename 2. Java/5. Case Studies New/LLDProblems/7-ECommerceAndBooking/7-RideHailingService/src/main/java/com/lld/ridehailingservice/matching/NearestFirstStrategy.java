package com.lld.ridehailingservice.matching;

import com.lld.ridehailingservice.entities.Driver;
import com.lld.ridehailingservice.entities.Location;
import com.lld.ridehailingservice.enums.DriverStatus;
import com.lld.ridehailingservice.enums.RideType;

import java.util.ArrayList;
import java.util.List;

public class NearestFirstStrategy implements MatchingStrategy {
    @Override
    public List<Driver> findCandidates(List<Driver> available, Location pickup, RideType type, int maxCandidates) {
        // Filter by type + available, sort by distance
        List<Driver> candidates = new ArrayList<>();
        for (Driver d : available) {
            if (d.getStatus() == DriverStatus.AVAILABLE && d.getVehicle().getType() == type) {
                candidates.add(d);
            }
        }
        candidates.sort((a, b) -> Double.compare(
                a.getLocation().distanceTo(pickup),
                b.getLocation().distanceTo(pickup)));
        return candidates.subList(0, Math.min(candidates.size(), maxCandidates));
    }
}
