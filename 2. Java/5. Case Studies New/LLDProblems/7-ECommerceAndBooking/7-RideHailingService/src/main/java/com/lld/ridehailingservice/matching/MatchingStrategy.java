package com.lld.ridehailingservice.matching;

import com.lld.ridehailingservice.entities.Driver;
import com.lld.ridehailingservice.entities.Location;
import com.lld.ridehailingservice.enums.RideType;

import java.util.List;

public interface MatchingStrategy {
    // Returns top N candidates sorted by preference
    List<Driver> findCandidates(List<Driver> available, Location pickup, RideType type, int maxCandidates);
}
