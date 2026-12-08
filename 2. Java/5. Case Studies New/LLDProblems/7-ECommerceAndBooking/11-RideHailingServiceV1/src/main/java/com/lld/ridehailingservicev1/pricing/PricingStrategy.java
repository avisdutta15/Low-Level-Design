package com.lld.ridehailingservicev1.pricing;

import com.lld.ridehailingservicev1.entities.Ride;

public interface PricingStrategy {
    double calculateFare(Ride ride);
}
