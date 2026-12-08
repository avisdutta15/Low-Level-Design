package com.lld.parkinglot.strategies.pricing;

import com.lld.parkinglot.entities.Ticket;
import com.lld.parkinglot.enums.VehicleType;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EventBasedPricing implements ParkingFeeStrategy {
    private final Map<VehicleType, Double> rates = new ConcurrentHashMap<>();

    public EventBasedPricing() {
        rates.put(VehicleType.TRUCK, 200.00);
        rates.put(VehicleType.CAR, 100.00);
        rates.put(VehicleType.BIKE, 50.00);
    }

    @Override
    public double calculateFee(Ticket ticket) {
        Duration duration = Duration.between(ticket.getEntryTime(), ticket.getExitTime());

        // Duration.toHours() truncates -- 45 minutes = 0 hours = ₹0 fee.
        // Use ceiling: ceil(totalMinutes / 60.0)
        long hours = (long) Math.ceil(duration.toMinutes() / 60.00);
        return hours * rates.get(ticket.getSpot().getVehicleType());
    }
}
