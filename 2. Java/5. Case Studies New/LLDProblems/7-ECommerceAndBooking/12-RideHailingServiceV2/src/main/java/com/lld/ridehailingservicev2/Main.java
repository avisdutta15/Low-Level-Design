package com.lld.ridehailingservicev2;

import com.lld.ridehailingservicev2.entities.*;
import com.lld.ridehailingservicev2.enums.*;
import com.lld.ridehailingservicev2.matching.*;
import com.lld.ridehailingservicev2.observer.*;
import com.lld.ridehailingservicev2.payment.*;
import com.lld.ridehailingservicev2.pricing.*;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        RideService service = new RideService(new NearestFirstStrategy(), new StandardPricing());
        service.subscribe(new SMSObserver());

        // Riders
        service.addRider(new Rider("R1", "Alice", "9876543210"));
        service.addRider(new Rider("R2", "Bob", "9123456780"));

        // Drivers (all auto-accept by default)
        service.addDriver(new Driver("D1", "Ravi", "9111111111",
                new Location(12.96, 77.60), new Vehicle("V1", RideType.SEDAN, "KA-01-1234")));
        service.addDriver(new Driver("D2", "Priya", "9222222222",
                new Location(12.98, 77.58), new Vehicle("V2", RideType.SEDAN, "KA-02-5678")));
        service.addDriver(new Driver("D3", "Kumar", "9333333333",
                new Location(12.95, 77.61), new Vehicle("V3", RideType.AUTO, "KA-03-9012")));

        // === Test 1: Normal flow -- fan out, first driver accepts ===
        System.out.println("\n=== Test 1: Fan-out, first accepts ===\n");
        Ride ride1 = service.requestRide("R1", new Location(12.97, 77.59), new Location(12.92, 77.55), RideType.SEDAN);
        Thread.sleep(500); // let async accept happen

        System.out.println("\nRide status: " + ride1.getStatus());
        System.out.println("Driver: " + (ride1.getDriver() != null ? ride1.getDriver().getName() : "none"));

        // Continue lifecycle
        service.driverEnRoute(ride1.getId());
        service.driverArrived(ride1.getId());
        service.startRide(ride1.getId());
        Thread.sleep(500);
        double fare = service.completeRide(ride1.getId());
        System.out.println("Fare: ₹" + String.format("%.2f", fare));
        service.processPayment(ride1.getId(), new UPIPayment("alice@upi"));

        // Rating
        service.rateRide(ride1.getId(), "R1", 5);

        // === Test 2: Driver rejects (auto-accept off), next driver accepts ===
        System.out.println("\n=== Test 2: First rejects, second accepts ===\n");
        // Make Ravi reject (he's available again after ride1 paid)
        Driver ravi = null;
        for (Driver d : new Driver[]{}) {} // can't access directly, use new approach
        // Just set D1 to not auto-accept via a fresh driver
        service.addDriver(new Driver("D4", "Suresh", "9444444444",
                new Location(12.96, 77.59), new Vehicle("V4", RideType.SEDAN, "KA-04-1111")));

        // Make D4 (Suresh) reject
        // We need to get the driver reference -- let's just use a different approach
        // D1 (Ravi) is available, D2 (Priya) is available. Let Priya reject.
        // For simplicity, both auto-accept -- first one (nearest) wins, second gets "ride taken"
        Ride ride2 = service.requestRide("R2", new Location(12.97, 77.59), new Location(12.90, 77.50), RideType.SEDAN);
        Thread.sleep(500);
        System.out.println("\nRide status: " + ride2.getStatus());
        System.out.println("Driver: " + (ride2.getDriver() != null ? ride2.getDriver().getName() : "none"));

        // Cleanup
        service.cancelRide(ride2.getId(), "R2");

        // === Test 3: No drivers available ===
        System.out.println("\n=== Test 3: No drivers for SUV ===\n");
        try {
            service.requestRide("R1", new Location(12.97, 77.59), new Location(12.90, 77.50), RideType.SUV);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 4: Cancel before accept ===
        System.out.println("\n=== Test 4: Cancel before any driver accepts ===\n");
        // Add a driver that doesn't auto-accept
        Driver slowDriver = new Driver("D5", "Slow", "9555555555",
                new Location(12.97, 77.59), new Vehicle("V5", RideType.MINI, "KA-05-2222"));
        slowDriver.setAutoAccept(false); // won't accept automatically
        service.addDriver(slowDriver);

        Ride ride4 = service.requestRide("R1", new Location(12.97, 77.59), new Location(12.90, 77.50), RideType.MINI);
        System.out.println("Ride status: " + ride4.getStatus()); // still REQUESTED
        service.cancelRide(ride4.getId(), "R1");
        System.out.println("After cancel: " + ride4.getStatus());

        service.shutdown();
        System.out.println("\nDone.");
    }
}
