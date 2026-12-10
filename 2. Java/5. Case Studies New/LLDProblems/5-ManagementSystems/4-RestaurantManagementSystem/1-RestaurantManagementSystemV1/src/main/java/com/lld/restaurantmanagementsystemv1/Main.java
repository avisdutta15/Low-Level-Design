package com.lld.restaurantmanagementsystemv1;

import com.lld.restaurantmanagementsystemv1.entities.*;
import com.lld.restaurantmanagementsystemv1.enums.SeatingArrangement;

import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        // -- Setup restaurant --
        Restaurant restaurant = new Restaurant("Spice Garden");
        Branch branch = restaurant.addBranch("B1", "MG Road, Bangalore");

        // -- Menu --
        Menu menu = branch.getMenu();
        menu.addItem(new MenuItem("BC", "Butter Chicken", 350));
        menu.addItem(new MenuItem("PT", "Paneer Tikka", 280));
        menu.addItem(new MenuItem("GJ", "Gulab Jamun", 120));
        menu.addItem(new MenuItem("BR", "Biryani", 300));

        // -- Tables --
        branch.addTable(new Table("T1", 4, SeatingArrangement.INDOOR));
        branch.addTable(new Table("T2", 2, SeatingArrangement.OUTDOOR));
        branch.addTable(new Table("T3", 6, SeatingArrangement.PRIVATE));

        // -- Staff --
        Chef chef = new Chef("C1", "Marco");
        Waiter waiter1 = new Waiter("W1", "Ravi");
        Waiter waiter2 = new Waiter("W2", "Priya");
        branch.addChef(chef);
        branch.addWaiter(waiter1);
        branch.addWaiter(waiter2);

        // -- Display menu --
        System.out.println("=== Menu ===\n");
        menu.display();

        // -- Reservation Flow --
        System.out.println("\n=== Reservation Flow ===\n");
        Customer alice = new Customer("Alice", "9876543210");
        Reservation res = branch.reserveTable(alice, "T1", LocalDateTime.now().plusHours(2));
        branch.seatReservation(res.getId(), waiter1);

        // -- Walk-in Flow --
        System.out.println("\n=== Walk-in Flow ===\n");
        branch.seatWalkIn("T2", waiter2);

        // -- Order + Full Lifecycle (T1) --
        System.out.println("\n=== Order Lifecycle (T1) ===\n");
        Order order1 = branch.createOrder("T1");
        order1.addItem(menu.getItem("BC"), 2);  // 2x Butter Chicken
        order1.addItem(menu.getItem("PT"), 1);  // 1x Paneer Tikka
        order1.addItem(menu.getItem("GJ"), 2);  // 2x Gulab Jamun
        System.out.println("    " + order1);
        for (Order.OrderItem item : order1.getItems()) {
            System.out.println("      " + item);
        }

        // Chef prepares (synchronous, blocks)
        branch.prepareOrder(order1.getId());
        System.out.println("    Status: " + order1.getStatus());

        // Waiter serves
        branch.serveOrder(order1.getId());
        System.out.println("    Status: " + order1.getStatus());

        // Bill + Pay
        branch.generateBill(order1.getId());
        branch.pay(order1.getId());

        // -- Order Lifecycle (T2) --
        System.out.println("\n=== Order Lifecycle (T2) ===\n");
        Order order2 = branch.createOrder("T2");
        order2.addItem(menu.getItem("BR"), 1);
        order2.addItem(menu.getItem("GJ"), 1);
        System.out.println("    " + order2);

        branch.prepareOrder(order2.getId());
        branch.serveOrder(order2.getId());
        branch.generateBill(order2.getId());
        branch.pay(order2.getId());

        // -- Cancel Reservation --
        System.out.println("\n=== Cancel Reservation ===\n");
        Customer bob = new Customer("Bob", "1234567890");
        Reservation res2 = branch.reserveTable(bob, "T3", LocalDateTime.now().plusHours(3));
        branch.cancelReservation(res2.getId());

        // -- Available tables after everything --
        System.out.println("\n=== Available Tables ===\n");
        for (Table t : branch.getAvailableTables(1)) {
            System.out.println("    " + t);
        }
    }
}
