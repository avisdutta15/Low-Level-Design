package com.lld.restaurantmanagementsystemv2;

import com.lld.restaurantmanagementsystemv2.billing.BillComponent;
import com.lld.restaurantmanagementsystemv2.entities.*;
import com.lld.restaurantmanagementsystemv2.enums.SeatingArrangement;
import com.lld.restaurantmanagementsystemv2.payment.*;
import com.lld.restaurantmanagementsystemv2.staff.*;

import java.time.LocalDateTime;
import java.util.List;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        // Setup
        List<Chef> chefs = List.of(new Chef("CH1", "Gordon"), new Chef("CH2", "Marco"));
        Branch branch = new Branch("B001", "MG Road", chefs);

        Restaurant restaurant = new Restaurant("Spice Garden");
        restaurant.addBranch(branch);

        // Waiters -- subscribe as observers
        Waiter ravi = new Waiter("W1", "Ravi");
        Waiter priya = new Waiter("W2", "Priya");
        branch.subscribe(ravi);
        branch.subscribe(priya);

        // Menu
        branch.getMenu().addItem(new MenuItem("M001", "Paneer Tikka", 250));
        branch.getMenu().addItem(new MenuItem("M002", "Chicken Wings", 350));
        branch.getMenu().addItem(new MenuItem("M003", "Butter Chicken", 400));
        branch.getMenu().addItem(new MenuItem("M004", "Biryani", 350));
        branch.getMenu().addItem(new MenuItem("M005", "Gulab Jamun", 150));

        // Tables
        branch.addTable(new Table("T1", 2, SeatingArrangement.INDOOR));
        branch.addTable(new Table("T2", 4, SeatingArrangement.OUTDOOR));
        branch.addTable(new Table("T3", 6, SeatingArrangement.PRIVATE));

        // === Walk-in: full automated flow ===
        System.out.println("\n=== Walk-in Flow ===\n");
        branch.seatWalkIn("T2", ravi);
        Order order = branch.createOrder("T2");
        order.addItem(new OrderItem(branch.getMenu().getItem("M001"), 2));
        order.addItem(new OrderItem(branch.getMenu().getItem("M003"), 1));
        order.addItem(new OrderItem(branch.getMenu().getItem("M005"), 3));

        branch.submitToKitchen(order.getId());
        Thread.sleep(4000); // wait for kitchen + auto-serve

        System.out.println("\nAll served: " + order.isFullyServed());
        BillComponent bill = branch.generateBill(order.getId(), 5.0, 50.0);
        System.out.println(bill.getDescription());
        System.out.println("Total: ₹" + String.format("%.2f", bill.calculateTotal()));
        branch.processPayment(order.getId(), new CardPayment("4111111111111111"), bill);

        // === Reservation flow ===
        System.out.println("\n=== Reservation Flow ===\n");
        Customer alice = new Customer("C001", "Alice", "9876543210");
        Reservation res = branch.reserveTable(alice, "T3", LocalDateTime.now().plusHours(1));

        branch.seatReservation(res.getId(), priya);
        Order order2 = branch.createOrder("T3");
        order2.addItem(new OrderItem(branch.getMenu().getItem("M002"), 1));
        order2.addItem(new OrderItem(branch.getMenu().getItem("M004"), 2));

        branch.submitToKitchen(order2.getId());
        Thread.sleep(3000);

        System.out.println("\nAll served: " + order2.isFullyServed());
        BillComponent bill2 = branch.generateBill(order2.getId(), 5.0, 30.0);
        System.out.println(bill2.getDescription());
        System.out.println("Total: ₹" + String.format("%.2f", bill2.calculateTotal()));
        branch.processPayment(order2.getId(), new CashPayment(), bill2);

        // === Cancel reservation ===
        System.out.println("\n=== Cancel Reservation ===\n");
        Reservation res2 = branch.reserveTable(new Customer("C002", "Bob", "9111111111"), "T1", LocalDateTime.now());
        System.out.println("Available before cancel: " + branch.getAvailableTables(2).size());
        branch.cancelReservation(res2.getId());
        System.out.println("Available after cancel: " + branch.getAvailableTables(2).size());

        // === Edge cases ===
        System.out.println("\n=== Edge Cases ===\n");

        // Order on non-occupied table
        try {
            branch.createOrder("T1");
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // Empty order to kitchen
        branch.seatWalkIn("T1", ravi);
        Order emptyOrder = branch.createOrder("T1");
        try {
            branch.submitToKitchen(emptyOrder.getId());
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // Cleanup
        ravi.shutdown();
        priya.shutdown();
        branch.shutdown();
        System.out.println("\nAll services shut down.");
    }
}
