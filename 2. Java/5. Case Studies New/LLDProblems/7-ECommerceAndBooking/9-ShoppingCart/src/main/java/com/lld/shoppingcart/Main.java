package com.lld.shoppingcart;

import com.lld.shoppingcart.entities.*;
import com.lld.shoppingcart.enums.CouponType;
import com.lld.shoppingcart.strategies.*;

import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        // Products
        Product laptop = new Product("P1", "Laptop", 50000, "Electronics", 10);
        Product mouse = new Product("P2", "Mouse", 500, "Electronics", 100);
        Product notebook = new Product("P3", "Notebook", 200, "Stationery", 50);
        Product pen = new Product("P4", "Pen", 50, "Stationery", 200);

        Customer customer = new Customer("C1", "Alice", "alice@email.com");
        ShoppingCart cart = new ShoppingCart(customer);

        // === Add items + aggregate ===
        System.out.println("=== Add Items ===\n");
        cart.addItem(laptop, 1);
        cart.addItem(mouse, 3);
        cart.addItem(notebook, 5);
        cart.addItem(pen, 10);
        cart.addItem(mouse, 2); // aggregate: 3 + 2 = 5
        System.out.println("Subtotal: ₹" + cart.getSubtotal());
        cart.getItems().forEach((id, item) ->
            System.out.println("  " + item.getProduct().getName() + " × " + item.getQuantity()));

        // === Stock validation ===
        System.out.println("\n=== Stock Validation ===\n");
        try {
            cart.addItem(laptop, 20);
        } catch (RuntimeException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        // === Update + Remove ===
        System.out.println("\n=== Update + Remove ===\n");
        cart.updateQuantity("P3", 2);
        cart.removeItem("P4");
        System.out.println("After update/remove -- Subtotal: ₹" + cart.getSubtotal());

        // === Percentage Coupon (10% off) ===
        System.out.println("\n=== Percentage Coupon (10% off) ===\n");
        Coupon seasonal = new Coupon("SUMMER10", CouponType.SEASONAL,
                new PercentageDiscount(10), LocalDateTime.now().plusDays(30), 1000);
        boolean applied = cart.applyCoupon(seasonal);
        System.out.println("Applied: " + applied + " | Total: ₹" + String.format("%.2f", cart.getTotal()));

        // === Replace with Bank Coupon (₹5000 off) ===
        System.out.println("\n=== Bank Coupon (₹5000 off, replaces previous) ===\n");
        Coupon bank = new Coupon("HDFC5000", CouponType.BANK,
                new FixedAmountDiscount(5000), LocalDateTime.now().plusDays(7), 10000);
        applied = cart.applyCoupon(bank);
        System.out.println("Applied: " + applied + " | Total: ₹" + String.format("%.2f", cart.getTotal()));
        System.out.println("Active coupon: " + cart.getAppliedCoupon().getCode());

        // === Category Discount (20% off Electronics) ===
        System.out.println("\n=== Category Coupon (20% off Electronics) ===\n");
        cart.removeCoupon();
        Coupon elec = new Coupon("ELEC20", CouponType.SEASONAL,
                new CategoryDiscount("Electronics", 20), LocalDateTime.now().plusDays(15), 0);
        cart.applyCoupon(elec);
        System.out.println("Subtotal: ₹" + cart.getSubtotal() + " | Total (20% off electronics): ₹" + String.format("%.2f", cart.getTotal()));

        // === Buy 2 Get 1 Free ===
        System.out.println("\n=== Buy 2 Get 1 Free (Mouse) ===\n");
        cart.removeCoupon();
        cart.updateQuantity("P2", 6); // 6 mice > pay for 4
        Coupon b2g1 = new Coupon("BUY2GET1", CouponType.LOYALTY,
                new BuyXGetYDiscount("P2", 2, 1), LocalDateTime.now().plusDays(10), 0);
        cart.applyCoupon(b2g1);
        System.out.println("Mouse qty: 6 | Total: ₹" + String.format("%.2f", cart.getTotal()));

        // === Expired Coupon ===
        System.out.println("\n=== Expired Coupon ===\n");
        cart.removeCoupon();
        Coupon expired = new Coupon("EXPIRED", CouponType.SEASONAL,
                new PercentageDiscount(50), LocalDateTime.now().minusDays(1), 0);
        applied = cart.applyCoupon(expired);
        System.out.println("Expired coupon applied: " + applied);

        // === Min Cart Value Not Met ===
        System.out.println("\n=== Min Cart Value Not Met ===\n");
        Coupon highMin = new Coupon("BIG100K", CouponType.BANK,
                new FixedAmountDiscount(10000), LocalDateTime.now().plusDays(30), 100000);
        applied = cart.applyCoupon(highMin);
        System.out.println("High-min coupon applied: " + applied);

        System.out.println("\nFinal subtotal: ₹" + cart.getSubtotal());
        System.out.println("Final total (no coupon): ₹" + cart.getTotal());
    }
}
