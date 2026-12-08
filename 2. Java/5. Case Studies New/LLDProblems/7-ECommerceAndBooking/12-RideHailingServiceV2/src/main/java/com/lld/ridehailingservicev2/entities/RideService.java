package com.lld.ridehailingservicev2.entities;

import com.lld.ridehailingservicev2.enums.*;
import com.lld.ridehailingservicev2.matching.MatchingStrategy;
import com.lld.ridehailingservicev2.observer.*;
import com.lld.ridehailingservicev2.payment.*;
import com.lld.ridehailingservicev2.pricing.PricingStrategy;
import com.lld.ridehailingservicev2.pricing.StandardPricing;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class RideService {
    private final ConcurrentHashMap<String, Rider> riders = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Driver> drivers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Ride> activeRides = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Ride> rideHistory = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<RideStatusObserver> statusObservers = new CopyOnWriteArrayList<>();

    // Track which drivers were notified for each ride (for "ride taken" cleanup)
    private final ConcurrentHashMap<String, List<Driver>> rideCandidates = new ConcurrentHashMap<>();

    private final MatchingStrategy matchingStrategy;
    private final PricingStrategy pricingStrategy;
    private final StandardPricing estimationPricing = new StandardPricing();
    private final ScheduledExecutorService timeoutScheduler = Executors.newScheduledThreadPool(1);
    private static final int MAX_CANDIDATES = 5;
    private static final int ACCEPT_TIMEOUT_SECONDS = 30;
    private static final double AVG_SPEED = 0.5;

    public RideService(MatchingStrategy matchingStrategy, PricingStrategy pricingStrategy) {
        this.matchingStrategy = matchingStrategy;
        this.pricingStrategy = pricingStrategy;
    }

    //  Setup 
    public void addRider(Rider rider) { riders.put(rider.getId(), rider); }

    public void addDriver(Driver driver) {
        drivers.put(driver.getId(), driver);
        // Inject callback so driver can call acceptRide
        driver.setAcceptRideCallback(this::acceptRide);
    }

    //  Status Observers (SMS, etc.) 
    public void subscribe(RideStatusObserver o) { statusObservers.add(o); }

    private void notifyStatus(RideNotificationType type, String rideId, String message) {
        RideNotification notification = new RideNotification(type, rideId, message);
        for (RideStatusObserver o : statusObservers) o.onNotification(notification);
    }

    //  Step 1: Rider requests ride > fan out to drivers 
    public Ride requestRide(String riderId, Location pickup, Location drop, RideType rideType) {
        Rider rider = riders.get(riderId);
        if (rider == null) throw new RuntimeException("Rider not found: " + riderId);

        // Estimate fare
        double distance = pickup.distanceTo(drop);
        int estMinutes = Math.max(1, (int) Math.ceil(distance / AVG_SPEED));
        double estimatedFare = estimationPricing.estimateFare(rideType, distance, estMinutes);

        // Create ride in REQUESTED state
        Ride ride = new Ride(rider, pickup, drop, rideType, estimatedFare);
        activeRides.put(ride.getId(), ride);

        System.out.println("[RideService] Ride " + ride.getId() + " created | Fare: ₹" + String.format("%.2f", estimatedFare));

        // Find candidate drivers
        List<Driver> candidates = matchingStrategy.findCandidates(
                new ArrayList<>(drivers.values()), pickup, rideType, MAX_CANDIDATES);

        if (candidates.isEmpty()) {
            ride.transition(RideStatus.REQUESTED, RideStatus.CANCELLED);
            activeRides.remove(ride.getId());
            throw new RuntimeException("No drivers available for " + rideType);
        }

        rideCandidates.put(ride.getId(), candidates);

        // Fan out -- push RideRequest to each candidate driver (observer notification)
        RideRequest request = new RideRequest(ride.getId(), rider.getName(), pickup, drop, rideType, estimatedFare);
        for (Driver driver : candidates) {
            driver.onRideAvailable(request);
        }

        // Start timeout -- if no one accepts in N seconds, cancel
        timeoutScheduler.schedule(() -> onTimeout(ride.getId()), ACCEPT_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        return ride;
    }

    //  Step 2: Driver calls this to accept (reactive -- driver-driven) 
    public void acceptRide(String driverId, String rideId) {
        Ride ride = activeRides.get(rideId);
        if (ride == null || ride.getStatus() != RideStatus.REQUESTED) return;

        Driver driver = drivers.get(driverId);
        if (driver == null || !driver.tryAssign()) return;

        // CAS on ride -- first driver wins
        if (!ride.tryAssign(driver)) {
            driver.release(); // lost the race
            return;
        }

        // Notify losers
        List<Driver> candidates = rideCandidates.remove(rideId);
        if (candidates != null) {
            for (Driver c : candidates) {
                if (!c.getId().equals(driverId)) c.onRideTaken(rideId);
            }
        }

        notifyStatus(RideNotificationType.DRIVER_MATCHED, rideId,
                "Driver " + driver.getName() + " accepted | " + driver.getVehicle().getPlateNumber());
    }

    //  Timeout: no one accepted 
    private void onTimeout(String rideId) {
        Ride ride = activeRides.get(rideId);
        if (ride == null) return;

        synchronized (ride) {
            if (ride.getStatus() != RideStatus.REQUESTED) return; // already matched or cancelled
            ride.transition(RideStatus.REQUESTED, RideStatus.CANCELLED);
        }

        activeRides.remove(rideId);
        rideCandidates.remove(rideId);
        notifyStatus(RideNotificationType.RIDE_CANCELLED, rideId, "No drivers accepted within timeout");
    }

    //  State transitions (after match -- same as V1) 
    public void driverEnRoute(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.MATCHED, RideStatus.DRIVER_EN_ROUTE);
        notifyStatus(RideNotificationType.DRIVER_EN_ROUTE, rideId, "Driver is on the way");
    }

    public void driverArrived(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.DRIVER_EN_ROUTE, RideStatus.ARRIVED);
        notifyStatus(RideNotificationType.DRIVER_ARRIVED, rideId, "Driver arrived at pickup");
    }

    public void startRide(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.ARRIVED, RideStatus.IN_PROGRESS);
        ride.setStartTime(LocalDateTime.now());
        notifyStatus(RideNotificationType.RIDE_STARTED, rideId, "Ride started");
    }

    public double completeRide(String rideId) {
        Ride ride = getRide(rideId);
        ride.transition(RideStatus.IN_PROGRESS, RideStatus.COMPLETED);
        ride.setEndTime(LocalDateTime.now());
        double actualFare = pricingStrategy.calculateFare(ride);
        ride.setFare(ride.getEstimatedFare()); // upfront pricing
        notifyStatus(RideNotificationType.RIDE_COMPLETED, rideId,
                "Estimated: ₹" + String.format("%.2f", ride.getEstimatedFare()) +
                " | Actual: ₹" + String.format("%.2f", actualFare) +
                " | Charged: ₹" + String.format("%.2f", ride.getFare()));
        return ride.getFare();
    }

    //  Payment 
    public PaymentResult processPayment(String rideId, PaymentModeStrategy paymentMode) {
        Ride ride = getRide(rideId);
        if (ride.getStatus() != RideStatus.COMPLETED) throw new RuntimeException("Ride not completed");
        PaymentResult result = paymentMode.pay(ride.getFare());
        if (result.isSuccess()) {
            ride.transition(RideStatus.COMPLETED, RideStatus.PAID);
            ride.getDriver().release();
            activeRides.remove(rideId);
            rideHistory.add(ride);
            notifyStatus(RideNotificationType.RIDE_PAID, rideId, "Payment: " + result.getMessage());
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
        rideCandidates.remove(rideId);
        notifyStatus(RideNotificationType.RIDE_CANCELLED, rideId, "Cancelled by " + cancelledBy);
    }

    //  Rating 
    public void rateRide(String rideId, String raterId, int score) {
        Ride ride = null;
        for (Ride r : rideHistory) {
            if (r.getId().equals(rideId)) { ride = r; break; }
        }
        if (ride == null) throw new RuntimeException("Ride not found");
        if (ride.getStatus() != RideStatus.PAID) throw new RuntimeException("Can only rate after payment");
        if (score < 1 || score > 5) throw new RuntimeException("Rating must be 1-5");

        if (raterId.equals(ride.getRider().getId())) {
            ride.setRiderRating(score);
            ride.getDriver().addRating(score);
            System.out.println("[Rating] " + ride.getRider().getName() + " rated driver " + ride.getDriver().getName() + ": " + score + "/5");
        } else if (raterId.equals(ride.getDriver().getId())) {
            ride.setDriverRating(score);
            ride.getRider().addRating(score);
            System.out.println("[Rating] " + ride.getDriver().getName() + " rated rider " + ride.getRider().getName() + ": " + score + "/5");
        }
    }

    private Ride getRide(String rideId) {
        Ride ride = activeRides.get(rideId);
        if (ride == null) throw new RuntimeException("Ride not found: " + rideId);
        return ride;
    }

    public void shutdown() { timeoutScheduler.shutdownNow(); }
}
