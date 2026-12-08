package com.lld.ridehailingservicev2.pricing;

import com.lld.ridehailingservicev2.entities.Ride;

public interface PricingStrategy {
    double calculateFare(Ride ride);
}
