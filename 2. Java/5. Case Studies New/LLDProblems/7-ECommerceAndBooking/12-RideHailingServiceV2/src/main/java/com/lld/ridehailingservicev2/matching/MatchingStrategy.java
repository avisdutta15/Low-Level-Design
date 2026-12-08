package com.lld.ridehailingservicev2.matching;

import com.lld.ridehailingservicev2.entities.Driver;
import com.lld.ridehailingservicev2.entities.Location;
import com.lld.ridehailingservicev2.enums.RideType;

import java.util.List;

public interface MatchingStrategy {
    // Returns top N candidates sorted by preference
    List<Driver> findCandidates(List<Driver> available, Location pickup, RideType type, int maxCandidates);
}
