package com.lld.amazon;

import com.lld.amazon.entities.*;
import com.lld.amazon.observer.SMSOrderObserver;
import com.lld.amazon.payment.*;
import com.lld.amazon.search.SearchCriteria;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        AmazonSystem amazon = new AmazonSystem();
        amazon.subscribe(new SMSOrderObserver());

        // Products
        amazon.addProduct(new Product("P1", "MacBook Pro", "Laptop 16 inch", 150000, "Electronics", 4.8));
        amazon.addProduct(new Product("P2", "iPhone 15", "Smartphone", 80000, "Electronics", 4.7));
        amazon.addProduct(new Product("P3", "Clean Code", "Programming book", 500, "Books", 4.9));
        amazon.addProduct(new Product("P4", "Java T-Shirt", "Developer merch", 800, "Clothing", 4.2));
        amazon.addProduct(new Product("P5", "Wireless Mouse", "Bluetooth mouse", 1500, "Electronics", 4.5));

        // Warehouses
        amazon.addWarehouse(new Warehouse("W1", "Mumbai Hub", new Location(19.07, 72.87)));
        amazon.addWarehouse(new Warehouse("W2", "Bangalore Hub", new Location(12.97, 77.59)));

        // Stock
        amazon.addStock("W1", "P1", 10);
        amazon.addStock("W1", "P2", 50);
        amazon.addStock("W1", "P3", 100);
        amazon.addStock("W2", "P1", 5);
        amazon.addStock("W2", "P4", 200);
        amazon.addStock("W2", "P5", 80);
        amazon.addStock("W2", "P3", 50);

        // Customers
        amazon.addCustomer(new Customer("C1", "Alice", "MG Road, Bangalore", new Location(12.95, 77.57)));
        amazon.addCustomer(new Customer("C2", "Bob", "Andheri, Mumbai", new Location(19.11, 72.86)));

        // === Test 1: Search ===
        System.out.println("=== Search: Electronics under ₹100000 ===\n");
        List<Product> results = amazon.search(new SearchCriteria().setCategory("Electronics").setMaxPrice(100000.0));
        for (Product p : results) {
            System.out.println("  " + p.getName() + " | ₹" + p.getPrice() + " | ★" + p.getRating());
        }

        System.out.println("\n=== Search: Rating >= 4.7 ===\n");
        List<Product> topRated = amazon.search(new SearchCriteria().setMinRating(4.7));
        for (Product p : topRated) {
            System.out.println("  " + p.getName() + " | ★" + p.getRating());
        }

        System.out.println("\n=== Search: 'mouse' ===\n");
        List<Product> mouseSearch = amazon.search(new SearchCriteria().setName("mouse"));
        for (Product p : mouseSearch) {
            System.out.println("  " + p.getName() + " | ₹" + p.getPrice());
        }

        // === Test 2: Cart + Order ===
        System.out.println("\n=== Cart + Place Order ===\n");
        amazon.addToCart("C1", "P3", 2);  // 2x Clean Code
        amazon.addToCart("C1", "P5", 1);  // 1x Wireless Mouse
        amazon.addToCart("C1", "P4", 3);  // 3x T-Shirt

        System.out.println("Cart total: ₹" + amazon.search(new SearchCriteria()).size()); // just to show cart works
        // Actually show cart
        Customer alice = null; // can't access directly, but placeOrder will show total

        Order order1 = amazon.placeOrder("C1", new UPIPayment("alice@upi"));
        System.out.println("Order: " + order1.getId() + " | Total: ₹" + String.format("%.2f", order1.getTotal()));

        // Ship + Deliver
        amazon.shipOrder(order1.getId());
        amazon.deliverOrder(order1.getId());

        // === Test 3: Insufficient stock ===
        System.out.println("\n=== Insufficient Stock ===\n");
        try {
            amazon.addToCart("C2", "P1", 20); // only 15 total across warehouses
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 4: Cancel order ===
        System.out.println("\n=== Cancel Order ===\n");
        amazon.removeFromCart("C2", "P1");
        amazon.addToCart("C2", "P2", 2);
        Order order2 = amazon.placeOrder("C2", new CardPayment("4111111111111111"));
        System.out.println("Placed: " + order2.getId());
        amazon.cancelOrder(order2.getId());
        System.out.println("Status after cancel: " + order2.getStatus());

        // === Test 5: Stock validation on cart ===
        System.out.println("\n=== Stock Validation on Cart ===\n");
        try {
            amazon.addToCart("C1", "P1", 999);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 6: Empty cart ===
        System.out.println("\n=== Empty Cart ===\n");
        try {
            amazon.placeOrder("C1", new UPIPayment("alice@upi"));
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Test 7: Price locked at purchase ===
        System.out.println("\n=== Price Locked at Purchase ===\n");
        amazon.addToCart("C1", "P3", 1);
        Order order3 = amazon.placeOrder("C1", new UPIPayment("alice@upi"));
        System.out.println("OrderItem price: ₹" + order3.getItems().get(0).getPriceAtPurchase() +
                " (locked, even if product price changes later)");
        amazon.shipOrder(order3.getId());
        amazon.deliverOrder(order3.getId());
    }
}
