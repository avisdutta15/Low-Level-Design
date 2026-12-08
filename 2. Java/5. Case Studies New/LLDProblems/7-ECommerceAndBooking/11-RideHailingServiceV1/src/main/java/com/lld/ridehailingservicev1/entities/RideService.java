package com.lld.ridehailingservicev1.entities;

import com.lld.ridehailingservicev1.enums.*;
import com.lld.ridehailingservicev1.matching.MatchingService;
import com.lld.ridehailingservicev1.observer.*;
import com.lld.ridehailingservicev1.payment.*;
import com.lld.ridehailingservicev1.pricing.FareEstimationService;
import com.lld.ridehailingservicev1.pricing.PricingStrategy;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class RideService {
    private final ConcurrentHashMap<String, Rider> riders = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Driver> drivers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Ride> activeRides = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Ride> rideHistory = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<RideObserver> observers = new CopyOnWriteArrayList<>();
    private final ConcurrentHashMap<String, FareEstimate> estimates = new ConcurrentHashMap<>();
    private final MatchingService matchingService;
    private final PricingStrategy pricingStrategy;
    private final FareEstimationService fareEstimationService;

    public RideService(MatchingService matchingService, PricingStrategy pricingStrategy) {
        this.matchingService = matchingService;
        this.pricingStrategy = pricingStrategy;
        this.fareEstimationService = new FareEstimationService();
    }

    //  Setup 
    public void addRider(Rider rider) { riders.put(rider.getId(), rider); }
    public void addDriver(Driver driver) { drivers.put(driver.getId(), driver); }

    //  Step 1: Rider gets fare estimate (one-time use, TTL enforced) 
    public FareEstimate getEstimate(Location pickup, Location drop) {
        FareEstimate estimate = fareEstimationService.getEstimate(pickup, drop, drivers.values());
        estimates.put(estimate.getId(), estimate);
        return estimate;
    }

    //  Step 2: Rider picks a type and confirms (estimate validated) 
    public Ride requestRide(String riderId, String estimateId, RideType rideType) {
        Rider rider = riders.get(riderId);
        if (rider == null) throw new RuntimeException("Rider not found: " + riderId);

        // Validate estimate -- one-time use, remove on use
        FareEstimate estimate = estimates.remove(estimateId);
        if (estimate == null) throw new RuntimeException("Estimate not found or already used");
        if (estimate.isExpired()) throw new RuntimeException("Estimate expired, please refresh");

        RideOption option = estimate.getOption(rideType);
        if (option == null || !option.isAvailable())
            throw new RuntimeException("Ride type " + rideType + " not available");

        Ride ride = new Ride(rider, estimate.getPickup(), estimate.getDrop(), rideType);
        ride.setEstimatedFare(option.getEstimatedFare());

        // Find and assign driver
        Driver matched = matchingService.match(drivers.values(), estimate.getPickup(), rideType);
        if (matched == null) {
            ride.transition(RideStatus.REQUESTED, RideStatus.CANCELLED);
            throw new RuntimeException("No drivers available for " + rideType);
        }

        // tryAssign sets AVAILABLE > ON_RIDE
        if (!matched.tryAssign()) {
            throw new RuntimeException("Driver became unavailable, retry");
        }

        ride.setDriver(matched);
        ride.transition(RideStatus.REQUESTED, RideStatus.MATCHED);
        activeRides.put(ride.getId(), ride);

        notify(RideEvent.DRIVER_MATCHED, ride,
                "Driver " + matched.getName() + " | Estimated fare: ₹" + String.format("%.2f", ride.getEstimatedFare()));
        return ride;
    }

    //  Legacy: request without estimate (for testing/backward compat) 
    public Ride requestRide(String riderId, Location pickup, Location drop, RideType rideType) {
        FareEstimate estimate = getEstimate(pickup, drop);
        return requestRide(riderId, estimate.getId(), rideType);
    }

    //  Observer 
    public void subscribe(RideObserver o) { observers.add(o); }

    private void notifyObservers(RideEventData data) {
        for (RideObserver o : observers) o.onEvent(data);
    }

    private void notify(RideEvent event, Ride ride, String message) {
        String driverName = ride.getDriver() != null ? ride.getDriver().getName() : "N/A";
        notifyObservers(new RideEventData(event, ride.getId(), ride.getRider().getName(), driverName, message));
    }

    //  State transitions 
    public void driverEnRoute(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.MATCHED, RideStatus.DRIVER_EN_ROUTE);
        notify(RideEvent.DRIVER_EN_ROUTE, ride, "Driver is on the way");
    }

    public void driverArrived(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.DRIVER_EN_ROUTE, RideStatus.ARRIVED);
        notify(RideEvent.DRIVER_ARRIVED, ride, "Driver arrived at pickup");
    }

    public void startRide(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.ARRIVED, RideStatus.IN_PROGRESS);
        ride.setStartTime(LocalDateTime.now());
        notify(RideEvent.RIDE_STARTED, ride, "Ride started");
    }

    public double completeRide(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.IN_PROGRESS, RideStatus.COMPLETED);
        ride.setEndTime(LocalDateTime.now());

        double actualFare = pricingStrategy.calculateFare(ride);
        ride.setFare(ride.getEstimatedFare()); // rider pays estimated (upfront pricing)

        notify(RideEvent.RIDE_COMPLETED, ride, "Estimated: ₹" + String.format("%.2f", ride.getEstimatedFare()) +
                " | Actual: ₹" + String.format("%.2f", actualFare) + " | Charged: ₹" + String.format("%.2f", ride.getFare()));
        return ride.getFare();
    }

    //  Payment 
    public PaymentResult processPayment(String rideId, PaymentModeStrategy paymentMode) {
        Ride ride = getRide(rideId);
        if (ride.getStatus() != RideStatus.COMPLETED)
            throw new RuntimeException("Ride not completed yet");

        PaymentResult result = paymentMode.pay(ride.getFare());
        if (result.isSuccess()) {
            ride.transition(RideStatus.COMPLETED, RideStatus.PAID);
            ride.getDriver().release(); // AVAILABLE again
            activeRides.remove(rideId);
            rideHistory.add(ride);
            notify(RideEvent.RIDE_PAID, ride, "Payment: " + result.getMessage());
        }
        return result;
    }

    //  Cancel 
    public void cancelRide(String rideId, String cancelledBy) {
        Ride ride = getRide(rideId);
        RideStatus status = ride.getStatus();
        if (status == RideStatus.IN_PROGRESS || status == RideStatus.COMPLETED || status == RideStatus.PAID)
            throw new RuntimeException("Cannot cancel ride in status: " + status);

        ride.transition(status, RideStatus.CANCELLED);
        if (ride.getDriver() != null) ride.getDriver().release();
        activeRides.remove(rideId);

        notify(RideEvent.RIDE_CANCELLED, ride, "Cancelled by " + cancelledBy);
    }

    //  Rating (two-way) 
    public void rateRide(String rideId, String raterId, int score) {
        Ride ride = rideHistory.stream()
                .filter(r -> r.getId().equals(rideId))
                .findFirst()
                .orElse(activeRides.get(rideId));
        if (ride == null) throw new RuntimeException("Ride not found");
        if (ride.getStatus() != RideStatus.PAID)
            throw new RuntimeException("Can only rate after payment");
        if (score < 1 || score > 5) throw new RuntimeException("Rating must be 1-5");

        if (raterId.equals(ride.getRider().getId())) {
            ride.setRiderRating(score);
            ride.getDriver().addRating(score);
            System.out.println("[Rating] " + ride.getRider().getName() + " rated driver " +
                    ride.getDriver().getName() + ": " + score + "/5");
        } else if (raterId.equals(ride.getDriver().getId())) {
            ride.setDriverRating(score);
            ride.getRider().addRating(score);
            System.out.println("[Rating] " + ride.getDriver().getName() + " rated rider " +
                    ride.getRider().getName() + ": " + score + "/5");
        } else {
            throw new RuntimeException("Rater not part of this ride");
        }
    }

    private Ride getRide(String rideId) {
        Ride ride = activeRides.get(rideId);
        if (ride == null) throw new RuntimeException("Ride not found: " + rideId);
        return ride;
    }
}
