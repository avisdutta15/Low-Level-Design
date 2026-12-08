package com.lld.ridehailingservice.pricing;

import com.lld.ridehailingservice.entities.Ride;

public interface PricingStrategy {
    double calculateFare(Ride ride);
}
