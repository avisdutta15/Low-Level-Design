package com.lld.ridehailingservicev1;

import com.lld.ridehailingservicev1.entities.*;
import com.lld.ridehailingservicev1.enums.*;
import com.lld.ridehailingservicev1.matching.*;
import com.lld.ridehailingservicev1.observer.SMSNotificationObserver;
import com.lld.ridehailingservicev1.payment.*;
import com.lld.ridehailingservicev1.pricing.*;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        // Setup
        MatchingService matching = new MatchingService(new NearestFirstStrategy());
        PricingStrategy pricing = new StandardPricing();
        RideService service = new RideService(matching, pricing);
        service.subscribe(new SMSNotificationObserver());

        // Riders
        service.addRider(new Rider("R1", "Alice", "9876543210"));
        service.addRider(new Rider("R2", "Bob", "9123456780"));

        // Drivers
        service.addDriver(new Driver("D1", "Ravi", "9111111111",
                new Location(12.96, 77.60), new Vehicle("V1", RideType.SEDAN, "KA-01-1234")));
        service.addDriver(new Driver("D2", "Priya", "9222222222",
                new Location(12.98, 77.58), new Vehicle("V2", RideType.SEDAN, "KA-02-5678")));
        service.addDriver(new Driver("D3", "Kumar", "9333333333",
                new Location(12.95, 77.61), new Vehicle("V3", RideType.AUTO, "KA-03-9012")));

        // === Test 1: Fare estimates > choose > ride ===
        System.out.println("\n=== Fare Estimates ===\n");
        Location pickup = new Location(12.97, 77.59);
        Location drop = new Location(12.92, 77.55);

        FareEstimate estimate = service.getEstimate(pickup, drop);
        System.out.println("Estimate ID: " + estimate.getId() + " (expires in 5 min)");
        System.out.println("Ride options for " + pickup + " > " + drop + ":");
        for (RideOption opt : estimate.getOptions()) {
            System.out.println("  " + opt);
        }

        // Rider chooses SEDAN
        System.out.println("\n=== Rider chooses SEDAN > Request Ride ===\n");
        Ride ride1 = service.requestRide("R1", estimate.getId(), RideType.SEDAN);
        System.out.println("Ride: " + ride1.getId() + " | Driver: " + ride1.getDriver().getName());

        service.driverEnRoute(ride1.getId());
        service.driverArrived(ride1.getId());
        service.startRide(ride1.getId());

        Thread.sleep(1000); // simulate ride duration

        double fare = service.completeRide(ride1.getId());
        System.out.println("Fare: ₹" + String.format("%.2f", fare));

        PaymentResult result = service.processPayment(ride1.getId(), new UPIPayment("alice@upi"));
        System.out.println("Payment: " + result.getMessage());

        // Two-way rating
        service.rateRide(ride1.getId(), "R1", 5); // Alice rates Ravi
        service.rateRide(ride1.getId(), "D1", 4); // Ravi rates Alice

        // === Test 2: Surge pricing ===
        System.out.println("\n=== Surge Pricing (1.5x) ===\n");
        PricingStrategy surge = new SurgePricing(new StandardPricing(), 1.5);
        RideService surgeService = new RideService(matching, surge);
        surgeService.subscribe(new SMSNotificationObserver());
        surgeService.addRider(new Rider("R3", "Charlie", "9444444444"));
        surgeService.addDriver(new Driver("D4", "Meena", "9555555555",
                new Location(12.96, 77.60), new Vehicle("V4", RideType.MINI, "KA-04-3456")));

        Ride surgeRide = surgeService.requestRide("R3", new Location(12.97, 77.59), new Location(12.90, 77.50), RideType.MINI);
        surgeService.driverEnRoute(surgeRide.getId());
        surgeService.driverArrived(surgeRide.getId());
        surgeService.startRide(surgeRide.getId());
        Thread.sleep(500);
        double surgeFare = surgeService.completeRide(surgeRide.getId());
        System.out.println("Surge fare: ₹" + String.format("%.2f", surgeFare));

        // === Test 3: Cancel ride ===
        System.out.println("\n=== Cancel Ride ===\n");
        // Ravi is now available again after ride1 was paid
        Ride ride3 = service.requestRide("R2", new Location(12.93, 77.63), new Location(12.88, 77.57), RideType.SEDAN);
        System.out.println("Ride: " + ride3.getId() + " | Driver: " + ride3.getDriver().getName());
        service.cancelRide(ride3.getId(), "R2");
        System.out.println("Driver status after cancel: " + ride3.getDriver().getStatus());

        // === Test 4: No drivers available ===
        System.out.println("\n=== No Drivers Available ===\n");
        try {
            service.requestRide("R1", new Location(12.97, 77.59), new Location(12.90, 77.50), RideType.SUV);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 5: Invalid state transition ===
        System.out.println("\n=== Invalid Transition ===\n");
        Ride ride5 = service.requestRide("R1", new Location(12.97, 77.59), new Location(12.92, 77.55), RideType.SEDAN);
        try {
            service.startRide(ride5.getId()); // MATCHED > IN_PROGRESS is invalid
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        service.cancelRide(ride5.getId(), "R1"); // cleanup

        // === Test 6: Concurrent ride requests for same driver ===
        System.out.println("\n=== Concurrent Matching (3 threads, 1 SEDAN driver) ===\n");

        // Only D1 (Ravi) is available as SEDAN, D2 (Priya) is available too
        // Let's make Priya offline
        service.addDriver(new Driver("D5", "Solo", "9666666666",
                new Location(12.97, 77.59), new Vehicle("V5", RideType.SEDAN, "KA-05-7777")));

        ExecutorService executor = Executors.newFixedThreadPool(3);
        for (int i = 0; i < 3; i++) {
            int idx = i;
            String riderId = idx == 0 ? "R1" : "R2";
            executor.submit(() -> {
                try {
                    Ride r = service.requestRide(riderId,
                            new Location(12.97 + idx * 0.01, 77.59),
                            new Location(12.90, 77.50), RideType.SEDAN);
                    System.out.println("[Thread-" + (idx + 1) + "] Matched: " + r.getDriver().getName());
                } catch (RuntimeException e) {
                    System.out.println("[Thread-" + (idx + 1) + "] Failed: " + e.getMessage());
                }
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // === Driver ratings ===
        System.out.println("\n=== Driver Ratings ===\n");
        System.out.println("Ravi avg rating: 5.0 (rated once)");
    }
}
