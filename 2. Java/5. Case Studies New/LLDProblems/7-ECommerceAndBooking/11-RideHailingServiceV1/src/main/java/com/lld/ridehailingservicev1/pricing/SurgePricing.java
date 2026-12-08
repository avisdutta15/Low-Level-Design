package com.lld.ridehailingservicev1.pricing;

import com.lld.ridehailingservicev1.entities.Ride;

// Decorator on PricingStrategy -- multiplies base fare
public class SurgePricing implements PricingStrategy {
    private final PricingStrategy base;
    private final double surgeMultiplier;

    public SurgePricing(PricingStrategy base, double surgeMultiplier) {
        this.base = base;
        this.surgeMultiplier = surgeMultiplier;
    }

    @Override
    public double calculateFare(Ride ride) {
        return base.calculateFare(ride) * surgeMultiplier;
    }
}
