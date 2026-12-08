package com.lld.onlinefooddeliveryservice;

import com.lld.onlinefooddeliveryservice.entities.*;
import com.lld.onlinefooddeliveryservice.enums.RestaurantStatus;
import com.lld.onlinefooddeliveryservice.matching.NearestFirstStrategy;
import com.lld.onlinefooddeliveryservice.observer.SMSDeliveryObserver;
import com.lld.onlinefooddeliveryservice.payment.*;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        FoodDeliverySystem system = new FoodDeliverySystem(new NearestFirstStrategy());
        system.subscribe(new SMSDeliveryObserver());

        // Restaurants
        Restaurant biryani = new Restaurant("R1", "Biryani House", new Location(12.97, 77.59));
        biryani.getMenu().addItem(new MenuItem("M1", "Chicken Biryani", 250));
        biryani.getMenu().addItem(new MenuItem("M2", "Paneer Biryani", 200));
        biryani.getMenu().addItem(new MenuItem("M3", "Gulab Jamun", 80));

        Restaurant pizza = new Restaurant("R2", "Pizza Place", new Location(12.93, 77.63));
        pizza.getMenu().addItem(new MenuItem("M4", "Margherita", 300));
        pizza.getMenu().addItem(new MenuItem("M5", "Pepperoni", 400));

        system.addRestaurant(biryani);
        system.addRestaurant(pizza);

        // Customers
        system.addCustomer(new Customer("C1", "Alice", "9876543210", "MG Road", new Location(12.95, 77.57)));
        system.addCustomer(new Customer("C2", "Bob", "9123456780", "Koramangala", new Location(12.92, 77.62)));

        // Delivery Partners
        system.addPartner(new DeliveryPartner("P1", "Ravi", "9111111111", new Location(12.96, 77.58)));
        system.addPartner(new DeliveryPartner("P2", "Priya", "9222222222", new Location(12.94, 77.61)));

        // === Test 1: Full order lifecycle ===
        System.out.println("\n=== Full Order Lifecycle ===\n");
        List<OrderItem> items = List.of(
                new OrderItem(biryani.getMenu().getItem("M1"), 2),
                new OrderItem(biryani.getMenu().getItem("M3"), 4));
        Order order1 = system.placeOrder("C1", "R1", items);

        system.acceptOrder(order1.getId());
        system.startPreparing(order1.getId());
        system.markReady(order1.getId()); // auto-assigns partner

        System.out.println("Partner: " + order1.getPartner().getName());

        system.pickUpOrder(order1.getId());
        system.markEnRoute(order1.getId());
        system.deliverOrder(order1.getId());
        system.processPayment(order1.getId(), new UPIPayment("alice@upi"));
        system.rateOrder(order1.getId(), 5, 4);

        // === Test 2: Restaurant rejects ===
        System.out.println("\n=== Restaurant Rejects ===\n");
        Order order2 = system.placeOrder("C2", "R2",
                List.of(new OrderItem(pizza.getMenu().getItem("M4"), 1)));
        system.rejectOrder(order2.getId());

        // === Test 3: Cancel after accepting ===
        System.out.println("\n=== Cancel After Accepting ===\n");
        Order order3 = system.placeOrder("C1", "R2",
                List.of(new OrderItem(pizza.getMenu().getItem("M5"), 2)));
        system.acceptOrder(order3.getId());
        system.cancelOrder(order3.getId());

        // === Test 4: COD payment ===
        System.out.println("\n=== COD Payment ===\n");
        Order order4 = system.placeOrder("C2", "R1",
                List.of(new OrderItem(biryani.getMenu().getItem("M2"), 1)));
        system.acceptOrder(order4.getId());
        system.startPreparing(order4.getId());
        system.markReady(order4.getId());
        system.pickUpOrder(order4.getId());
        system.markEnRoute(order4.getId());
        system.deliverOrder(order4.getId());
        system.processPayment(order4.getId(), new CODPayment());
        system.rateOrder(order4.getId(), 4, 5);

        // === Test 5: Closed restaurant ===
        System.out.println("\n=== Closed Restaurant ===\n");
        biryani.setStatus(RestaurantStatus.CLOSED);
        try {
            system.placeOrder("C1", "R1",
                    List.of(new OrderItem(biryani.getMenu().getItem("M1"), 1)));
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 6: Invalid transition ===
        System.out.println("\n=== Invalid Transition ===\n");
        biryani.setStatus(RestaurantStatus.OPEN);
        Order order6 = system.placeOrder("C1", "R1",
                List.of(new OrderItem(biryani.getMenu().getItem("M1"), 1)));
        try {
            system.startPreparing(order6.getId()); // PLACED > PREPARING is invalid (must accept first)
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        system.cancelOrder(order6.getId());
    }
}
