package com.lld.onlinestockexchange;

import com.lld.onlinestockexchange.entities.*;
import com.lld.onlinestockexchange.enums.*;
import com.lld.onlinestockexchange.observer.*;

public class Main {
    public static void main(String[] args) {
        StockExchange exchange = new StockExchange();
        exchange.addOrderObserver(new ConsoleOrderNotifier());

        // Register users
        exchange.registerUser("alice", "Alice", 10000);
        exchange.registerUser("bob", "Bob", 5000);
        exchange.registerUser("charlie", "Charlie", 20000);

        // Give Bob some shares to sell
        exchange.addStock("bob", "AAPL", 50);
        exchange.addStock("bob", "GOOG", 20);
        exchange.addStock("charlie", "AAPL", 30);

        // Subscribe to AAPL price updates
        exchange.subscribeToPriceUpdates("AAPL", new ConsolePriceNotifier());

        // --- Scenario 1: Limit buy matches limit sell ---
        System.out.println("=== Scenario 1: Limit Buy Matches Limit Sell ===");
        // Bob sells 10 AAPL at Rs 150
        exchange.placeOrder("bob", "AAPL", OrderSide.SELL, OrderType.LIMIT, 150, 10);
        // Alice buys 10 AAPL at Rs 155 (willing to pay more -- matches at sell price Rs 150)
        exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.LIMIT, 155, 10);

        System.out.println("\n  Alice: " + exchange.getAccount("alice"));
        System.out.println("  Bob:   " + exchange.getAccount("bob"));

        // --- Scenario 2: Partial fill ---
        System.out.println("\n=== Scenario 2: Partial Fill ===");
        // Bob sells 5 AAPL at Rs 160
        exchange.placeOrder("bob", "AAPL", OrderSide.SELL, OrderType.LIMIT, 160, 5);
        // Alice buys 10 AAPL at Rs 160 -- only 5 available, partial fill
        String partialOrderId = exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.LIMIT, 160, 10);

        System.out.println("\n  Alice: " + exchange.getAccount("alice"));

        // --- Scenario 3: Fill the rest of Alice's partial order ---
        System.out.println("\n=== Scenario 3: Fill Remaining ===");
        // Charlie sells 5 AAPL at Rs 158 -- matches Alice's remaining 5 at Rs 158
        exchange.placeOrder("charlie", "AAPL", OrderSide.SELL, OrderType.LIMIT, 158, 5);

        System.out.println("\n  Alice:   " + exchange.getAccount("alice"));
        System.out.println("  Charlie: " + exchange.getAccount("charlie"));

        // --- Scenario 4: No match (price gap) ---
        System.out.println("\n=== Scenario 4: No Match (Price Gap) ===");
        // Alice bids Rs 100, but cheapest sell is higher
        exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.LIMIT, 100, 5);
        System.out.println("  (Order stays in book, no match)");

        // --- Scenario 5: Cancel order ---
        System.out.println("\n=== Scenario 5: Cancel Order ===");
        String cancelId = exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.LIMIT, 120, 10);
        System.out.println("  Before cancel: " + exchange.getAccount("alice"));
        boolean cancelled = exchange.cancelOrder(cancelId);
        System.out.println("  Cancelled: " + cancelled);
        System.out.println("  After cancel:  " + exchange.getAccount("alice"));

        // --- Scenario 6: Insufficient funds ---
        System.out.println("\n=== Scenario 6: Insufficient Funds ===");
        exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.LIMIT, 500, 100);
        // 500 * 100 = 50,000 > Alice's balance

        // --- Scenario 7: Insufficient shares ---
        System.out.println("\n=== Scenario 7: Insufficient Shares ===");
        exchange.placeOrder("alice", "AAPL", OrderSide.SELL, OrderType.LIMIT, 200, 100);
        // Alice doesn't have 100 AAPL

        // --- Scenario 8: Market order ---
        System.out.println("\n=== Scenario 8: Market Order ===");
        // Bob places a sell at Rs 170
        exchange.placeOrder("bob", "AAPL", OrderSide.SELL, OrderType.LIMIT, 170, 5);
        // Alice places a market buy -- matches immediately at Rs 170
        exchange.placeOrder("alice", "AAPL", OrderSide.BUY, OrderType.MARKET, 0, 5);

        System.out.println("\n  Alice: " + exchange.getAccount("alice"));
        System.out.println("  Bob:   " + exchange.getAccount("bob"));

        // --- Final state ---
        System.out.println("\n=== Final Price ===");
        System.out.println("  AAPL last traded: Rs" + exchange.getLastTradedPrice("AAPL"));
    }
}