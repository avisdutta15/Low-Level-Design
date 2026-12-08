package com.lld.ridehailingservicev1.matching;

import com.lld.ridehailingservicev1.entities.Driver;
import com.lld.ridehailingservicev1.entities.Location;
import com.lld.ridehailingservicev1.enums.RideType;

import java.util.List;

public interface MatchingStrategy {
    Driver findDriver(List<Driver> available, Location pickup, RideType type);
}
