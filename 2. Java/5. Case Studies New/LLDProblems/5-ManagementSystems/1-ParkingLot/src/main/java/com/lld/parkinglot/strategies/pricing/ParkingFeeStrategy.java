package com.lld.parkinglot.strategies.pricing;

import com.lld.parkinglot.entities.Ticket;

public interface ParkingFeeStrategy {
    double calculateFee(Ticket ticket);
}
